/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.utils;

import com.farao_community.farao.dichotomy.api.results.DichotomyResult;
import com.farao_community.farao.gridcapa_core_valid_commons.core_hub.CoreHub;
import com.farao_community.farao.gridcapa_core_valid_commons.core_hub.CoreHubsConfiguration;
import com.farao_community.farao.gridcapa_core_valid_commons.vertex.Vertex;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.resource.IvaByCnec;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.resource.IvasByCnecForTimestamp;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.CnecRamBranchData;
import com.farao_community.farao.rao_runner.api.resource.RaoSuccessResponse;
import org.apache.commons.collections4.map.MultiKeyMap;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.ComputeUtils.computeCnecVertexProduct;
import static java.math.BigDecimal.ZERO;
import static java.util.stream.Collectors.toMap;

public class IvaVolumesManager {

    private final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResultByVertex;
    private final List<CnecRamBranchData> criticalBranches;
    private final List<CoreHub> coreHubs;

    public IvaVolumesManager(final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResultByVertex,
                             final List<CnecRamBranchData> criticalBranches,
                             final CoreHubsConfiguration coreHubsConfiguration) {
        this.raoResultByVertex = raoResultByVertex;
        this.criticalBranches = criticalBranches.stream().filter(CnecRamBranchData::isFrench).toList();
        this.coreHubs = coreHubsConfiguration.getCoreHubs();
    }

    public static IvasByCnecForTimestamp getOrderedIvasByCnec(Map<String, BigDecimal> ivasByCnec, OffsetDateTime timestamp) {
        final List<IvaByCnec> ivaByCnecList = ivasByCnec.entrySet().stream().map(ivaByCnec -> new IvaByCnec(ivaByCnec.getKey(), ivaByCnec.getValue()))
                .sorted((o1, o2) -> o2.iva().compareTo(o1.iva()))
                .toList();
        return new IvasByCnecForTimestamp(timestamp, ivaByCnecList);
    }

    /**
     * @return Map with CNEC branch ID as key, total IVA as value
     */
    public Map<String, BigDecimal> computeTotalIvas() {

        final MultiKeyMap<String, BigDecimal> projectedIvas = computeProjectedIvas();
        final MultiKeyMap<String, BigDecimal> sharedIvas = computeSharedIvas(projectedIvas);
        return criticalBranches.stream().map(CnecRamBranchData::branchId)
                .collect(toMap(Function.identity(), branchId -> getMaxIvaForBranch(branchId, sharedIvas, projectedIvas)));
    }

    private BigDecimal getMaxIvaForBranch(final String branchId,
                                          final MultiKeyMap<String, BigDecimal> sharedIvas,
                                          final MultiKeyMap<String, BigDecimal> projectedIvas) {
        return raoResultByVertex.keySet().stream().map(vertex -> getTotalIva(branchId, sharedIvas, projectedIvas, vertex))
                .max(BigDecimal::compareTo)
                .orElse(ZERO);
    }

    private static BigDecimal getTotalIva(final String branchId,
                                          final MultiKeyMap<String, BigDecimal> sharedIvas,
                                          final MultiKeyMap<String, BigDecimal> projectedIvas,
                                          final Vertex vertex) {
        final String vertexIdAsString = vertexIdToString(vertex);
        return sharedIvas.get(branchId, vertexIdAsString).add(projectedIvas.get(branchId, vertexIdAsString));
    }

    /**
     * Computes projected IVAs per CNEC and vertex
     * If presolved then IVA value is ZERO
     *
     * @return MultiKeyMap with keys: CNEC ID and vertex ID as Strings
     */
    public MultiKeyMap<String, BigDecimal> computeProjectedIvas() {
        final MultiKeyMap<String, BigDecimal> projectedIvasByCnec = new MultiKeyMap<>();
        criticalBranches.forEach(cnec -> raoResultByVertex.forEach(
                (vertex, result) -> projectedIvasByCnec.put(cnec.branchId(), vertexIdToString(vertex), getProjectedIva(cnec, result, vertex))));
        return projectedIvasByCnec;
    }

    private BigDecimal getProjectedIva(final CnecRamBranchData cnec,
                                                final DichotomyResult<RaoSuccessResponse> result,
                                                final Vertex vertex) {
        if (result.getLowestInvalidStep() == null || cnec.isPresolved()) {
            return ZERO;
        }
        return getProjectedIvaValue(cnec, vertex);
    }

    /**
     * Computes shared IVAs per CNEC and vertex
     *
     * @return MultiKeyMap with keys: CNEC ID and vertex ID as Strings
     */
    public MultiKeyMap<String, BigDecimal> computeSharedIvas(MultiKeyMap<String, BigDecimal> projectedIvas) {
        final MultiKeyMap<String, BigDecimal> sharedIvasByCnec = new MultiKeyMap<>();
        criticalBranches.forEach(cnec -> raoResultByVertex.forEach(
                (vertex, result) -> {
                    final String vertexIdAsString = vertexIdToString(vertex);
                    final BigDecimal sharedIvaValue = getSharedIvaValue(cnec, vertex, result, projectedIvas.get(cnec.branchId(), vertexIdAsString));
                    sharedIvasByCnec.put(cnec.branchId(), vertexIdAsString, sharedIvaValue);
                }));

        return sharedIvasByCnec;
    }

    private static String vertexIdToString(final Vertex vertex) {
        return String.valueOf(vertex.vertexId());
    }

    private BigDecimal getSharedIvaValue(final CnecRamBranchData cnec,
                                         final Vertex vertex,
                                         final DichotomyResult<RaoSuccessResponse> result,
                                         final BigDecimal projectedIva) {
        if (result.getLowestInvalidStep() == null) {
            return ZERO;
        }
        double highestValidStepValue = result.getHighestValidStepValue();
        if (Double.isNaN(highestValidStepValue)) {
            highestValidStepValue = 1.0;
        }
        return BigDecimal.valueOf(highestValidStepValue)
                .multiply(computeCnecVertexProduct(vertex, cnec, coreHubs))
                .subtract(BigDecimal.valueOf(cnec.ram())
                                  .subtract(projectedIva))
                .abs();
    }

    private BigDecimal getProjectedIvaValue(final CnecRamBranchData cnec,
                                            final Vertex vertex) {
        return computeCnecVertexProduct(vertex, cnec, coreHubs).subtract(BigDecimal.valueOf(cnec.ram())).abs();
    }
}
