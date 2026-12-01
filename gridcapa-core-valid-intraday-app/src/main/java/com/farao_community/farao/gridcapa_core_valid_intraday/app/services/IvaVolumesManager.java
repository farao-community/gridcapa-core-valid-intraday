/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.services;

import com.farao_community.farao.gridcapa_core_valid_commons.core_hub.CoreHub;
import com.farao_community.farao.gridcapa_core_valid_commons.core_hub.CoreHubsConfiguration;
import com.farao_community.farao.gridcapa_core_valid_commons.vertex.Vertex;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.CnecRamBranchData;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.CoreValidIntradayTaskParameters;
import com.farao_community.farao.rao_runner.api.resource.RaoSuccessResponse;
import com.farao_community.gridcapa_core_valid_intraday.xsd.f645.ConstResultType;
import com.farao_community.gridcapa_core_valid_intraday.xsd.f645.CriticalBranchType;
import com.farao_community.gridcapa_core_valid_intraday.xsd.f645.FlowBasedDomainType;
import com.farao_community.gridcapa_core_valid_intraday.xsd.f645.IntervalType;
import org.apache.commons.collections.map.MultiKeyMap;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.CoreValidIntradayConstants.FRENCH_TSO_EIC;
import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.ComputeUtils.computeCnecVertexProduct;
import static java.math.BigDecimal.ZERO;

public class IvaVolumesManager {
    private static final String FR = "FR";
    private final List<Vertex> vertices;
    private static final String FRENCH_TSO_EIC = "10YFR-RTE------C";

    private final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResultByVertex;
    private final BigDecimal frenchMarketGlobalNetPosition;
    private final List<CnecRamBranchData> criticalBranches;
    private final List<CoreHub> coreHubs;

    public IvaVolumesManager(final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResultByVertex,
                             final Map<String, Double> globalNetPostions,
                             final List<CnecRamBranchData> criticalBranches,
                             final CoreHubsConfiguration coreHubsConfiguration) {
        this.raoResultByVertex = raoResultByVertex;
        // global = in regard to the whole zone, France excluded
        this.frenchMarketGlobalNetPosition = BigDecimal.valueOf(globalNetPostions.get(FRENCH_TSO_EIC));
        this.criticalBranches = criticalBranches.stream().filter(CnecRamBranchData::isFrench).toList();
        this.coreHubs = coreHubsConfiguration.getCoreHubs();
    }

    /**
     * Computes projected IVAs per CNEC and vertex
     * If presolved then IVA value is ZERO
     * @return MultiKeyMap with keys: CNEC ID and vertex ID
     */
    public MultiKeyMap computeProjectedIvas() {
        final MultiKeyMap projectedIvasByCnec = new MultiKeyMap();
        criticalBranches.forEach(
                cnec -> raoResultByVertex.forEach(
                        (vertex, result) -> projectedIvasByCnec.put(
                                cnec.branchId(),
                                vertex.vertexId(),
                                cnec.presolved()
                                        ? ZERO
                                        : getProjectedIvaValue(cnec, vertex))));
        return projectedIvasByCnec;
    }

    public MultiKeyMap computeSharedIvas(MultiKeyMap projectedIvas) {
        final MultiKeyMap sharedIvasByCnec = new MultiKeyMap();
        criticalBranches.forEach(
                cnec -> raoResultByVertex.forEach(
                        (vertex, result) -> sharedIvasByCnec.put(
                                cnec.branchId(),
                                vertex.vertexId(),
                                getSharedIvaValue(cnec, vertex, result, (BigDecimal) projectedIvas.get(cnec.branchId(), vertex.vertexId())))));

        return sharedIvasByCnec;
    }

    private BigDecimal getSharedIvaValue(final CnecRamBranchData cnec,
                                         final Vertex vertex,
                                         final DichotomyResult<RaoSuccessResponse> result,
                                         final BigDecimal projectedIva) {
        return BigDecimal.valueOf(result.getHighestValidStepValue())
                .multiply(computeCnecVertexProduct(vertex, cnec, coreHubs))
                .subtract(
                        BigDecimal.valueOf(cnec.ram()).subtract(projectedIva)
                )
                .abs();
    }

    private BigDecimal getProjectedIvaValue(final CnecRamBranchData cnec,
                                            final Vertex vertex) {
        return computeCnecVertexProduct(vertex, cnec, coreHubs).subtract(BigDecimal.valueOf(cnec.ram())).abs();
    }

    public Map<String, BigDecimal> computeIvaVolumes(final double riskMarginInMW,
                                                     final RaoService raoService,
                                                     final CoreValidIntradayTaskParameters params) {
        final Map<String, BigDecimal> idToIva = new HashMap<>();
        final BigDecimal margin = BigDecimal.valueOf(riskMarginInMW);
        final BigDecimal frmMargin = toProportion(params.getFrmMarginPercentage());
        final BigDecimal minRamMccc = toProportion(params.getMinRamMccc());

        for (final CriticalBranchType branch : this.criticalBranches) {
            final BigDecimal frm = getFrm(branch, frmMargin);
            final BigDecimal frmWithRisk = frm.add(margin);

            final BigDecimal iva = this.vertices.stream()
                    .filter(v -> getMarginFromMarket(branch, v).compareTo(frmWithRisk) >= 0) // margin > FRM
                    .map(v -> raoService.computeIvaVolume(branch, v))
                    .max(BigDecimal::compareTo)
                    .orElse(ZERO);

            final BigDecimal branchIvaMax = getBranchIvaMax(branch, frm, minRamMccc);
            idToIva.put(branch.getId(), iva.min(branchIvaMax));
        }

        return idToIva;
    }

    private BigDecimal getBranchIvaMax(final CriticalBranchType branch,
                                       final BigDecimal frm,
                                       final BigDecimal minRamMccc) {
        return BigDecimal.valueOf(branch.getFMax())
                .multiply(BigDecimal.ONE.subtract(minRamMccc))
                .subtract(frm)
                .subtract(BigDecimal.valueOf(branch.getF0Core()))
                //AMR and CVA are still not available in file, when they will be, uncomment
                //.add(BigDecimal.valueOf(branch.getAmr()))
                //.add(BigDecimal.valueOf(branch.getCva()))
                .setScale(0, RoundingMode.HALF_EVEN)
                .max(ZERO);
    }

    private static Stream<CriticalBranchType> getCriticalBranchesFromInterval(final IntervalType interval) {
        return interval.getFlowBasedDomain().stream()
                .flatMap(IvaVolumesManager::getConstraintResultStream)
                .map(ConstResultType::getCriticalBranch)
                .filter(IvaVolumesManager::isFrenchOrigin);
    }

    private static Stream<ConstResultType> getConstraintResultStream(final FlowBasedDomainType domain) {

        if (domain.getConstraintResults() == null || domain.getConstraintResults().getConstraintResult() == null) {
            return Stream.empty();
        } else {
            return domain.getConstraintResults().getConstraintResult().stream();
        }
    }

    private static boolean isFrenchOrigin(final CriticalBranchType criticalBranch) {
        return FR.equals(criticalBranch.getTsoOrigin());
    }

    /**
     * ∆F∆NP = PTDFZS * (NP_Xi – NP_RefProg), the flow discrepancy caused by the shift from RefProg to the vertex Xi
     *
     * @param criticalBranch the critical branch for which we want to select the Zone-To-Slack PTDF
     * @param vertexNP       the vertex net position (NP_Xi)
     * @return ∆F∆NP
     */
    private BigDecimal getFlowGap(final CriticalBranchType criticalBranch,
                                  final BigDecimal vertexNP) {
        return ptdfsZsByBranch.getOrDefault(criticalBranch.getId(), ZERO)
                .multiply(vertexNP.subtract(frenchMarketGlobalNetPosition));
    }

    /**
     * RAM_Xi,CNEi = RAM_RefProg,CNEi – ∆F∆NP(NP_Xi)
     *
     * @param criticalBranch the branch for which we want to calculate the margin
     * @param vertex         the vertex to use for calculation
     * @return RAM_Xi,CNEi
     */
    private BigDecimal getMarginFromMarket(final CriticalBranchType criticalBranch,
                                           final Vertex vertex) {
        final BigDecimal ramRefProg = BigDecimal.valueOf(criticalBranch.getFMax()
                                                         - criticalBranch.getFRef()
                                                         - criticalBranch.getFrmMw());

        final BigDecimal frenchPosVertex = BigDecimal.valueOf(Optional.ofNullable(vertex.coordinates().get(FR))
                                                                      .orElseThrow());

        return ramRefProg.subtract(getFlowGap(criticalBranch, frenchPosVertex));
    }

    private static BigDecimal getFrm(final CriticalBranchType criticalBranch,
                                     final BigDecimal frmMarginValue) {
        return frmMarginValue.multiply(BigDecimal.valueOf(criticalBranch.getFMax()));
    }

    private BigDecimal toProportion(final int value) {
        return BigDecimal.valueOf(value).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_EVEN);
    }
}
