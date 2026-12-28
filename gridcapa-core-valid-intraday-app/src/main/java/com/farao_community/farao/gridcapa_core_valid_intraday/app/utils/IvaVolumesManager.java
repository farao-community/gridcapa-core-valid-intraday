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
import com.farao_community.farao.gridcapa_core_valid_intraday.api.resource.IvaByCnecAndVertex;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.resource.IvasByCnecAndVertexForTimestamp;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.CnecRamBranchData;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.VertexToFrenchCnecs;
import com.farao_community.farao.rao_runner.api.resource.RaoSuccessResponse;
import org.apache.commons.collections4.keyvalue.MultiKey;
import org.apache.commons.collections4.map.MultiKeyMap;
import org.slf4j.Logger;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.ComputeUtils.computeCnecVertexProduct;
import static java.math.BigDecimal.ZERO;

public class IvaVolumesManager {

    private final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResultByVertex;
    private final List<VertexToFrenchCnecs> verticesToFrenchCnecs;
    private final List<CoreHub> coreHubs;
    private final Logger businessLogger;

    public IvaVolumesManager(final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResultByVertex,
                             final List<VertexToFrenchCnecs> verticesToFrenchCnecs,
                             final CoreHubsConfiguration coreHubsConfiguration,
                             final Logger businessLogger) {
        this.raoResultByVertex = raoResultByVertex;
        this.verticesToFrenchCnecs = verticesToFrenchCnecs;
        this.coreHubs = coreHubsConfiguration.getCoreHubs();
        this.businessLogger = businessLogger;
    }

    /**
     *
     * @param ivasByCnecAndVertex MultiKeyMap
     * @param timestamp           the process timestamp
     * @return                    the output format for the json file
     */
    public static IvasByCnecAndVertexForTimestamp getOrderedIvasByCnec(MultiKeyMap<String, BigDecimal> ivasByCnecAndVertex,
                                                                       OffsetDateTime timestamp) {
        final List<IvaByCnecAndVertex> ivaByCnecAndVertexList = ivasByCnecAndVertex.entrySet().stream()
                .map(IvaVolumesManager::getIvaByCnecAndVertex)
                .sorted(Comparator.comparing(IvaByCnecAndVertex::vertexId).thenComparing((o1, o2) -> o2.iva().compareTo(o1.iva())))
                .toList();
        return new IvasByCnecAndVertexForTimestamp(timestamp, ivaByCnecAndVertexList);
    }

    private static IvaByCnecAndVertex getIvaByCnecAndVertex(final Map.Entry<MultiKey<? extends String>, BigDecimal> ivaByCnec) {
        return new IvaByCnecAndVertex(ivaByCnec.getKey().getKey(0), ivaByCnec.getKey().getKey(1), ivaByCnec.getValue());
    }

    /**
     * @return Map with CNEC branch ID as key, total IVA as value
     */
    public MultiKeyMap<String, BigDecimal> computeTotalIvas() {

        final MultiKeyMap<String, BigDecimal> projectedIvas = computeProjectedIvas();
        final MultiKeyMap<String, BigDecimal> sharedIvas = computeSharedIvas(projectedIvas);
        final MultiKeyMap<String, BigDecimal> totalIvas = new MultiKeyMap<>();
        verticesToFrenchCnecs.forEach(vfc -> {
            final String vertexId = vertexIdToString(vfc.vertex());
            vfc.frenchCnecs().forEach(cnec -> computeIva(cnec, totalIvas, vertexId, sharedIvas, projectedIvas));
        });
        return totalIvas;
    }

    private void computeIva(final CnecRamBranchData cnec,
                           final MultiKeyMap<String, BigDecimal> totalIvas,
                           final String vertexId,
                           final MultiKeyMap<String, BigDecimal> sharedIvas,
                           final MultiKeyMap<String, BigDecimal> projectedIvas) {
        final String branchId = cnec.branchId();
        totalIvas.put(branchId, vertexId, getMaxIvaForBranch(branchId, sharedIvas, projectedIvas));
    }

    private BigDecimal getMaxIvaForBranch(final String branchId,
                                          final MultiKeyMap<String, BigDecimal> sharedIvas,
                                          final MultiKeyMap<String, BigDecimal> projectedIvas) {
        return raoResultByVertex.keySet().stream().map(vertex -> getTotalIva(branchId, sharedIvas, projectedIvas, vertex))
                .max(BigDecimal::compareTo)
                .orElse(ZERO);
    }

    private BigDecimal getTotalIva(final String branchId,
                                          final MultiKeyMap<String, BigDecimal> sharedIvas,
                                          final MultiKeyMap<String, BigDecimal> projectedIvas,
                                          final Vertex vertex) {
        final String vertexIdAsString = vertexIdToString(vertex);
        final BigDecimal sharedIva = sharedIvas.get(branchId, vertexIdAsString);
        final BigDecimal projectedIva = projectedIvas.get(branchId, vertexIdAsString);
        final BigDecimal sharedIvaNotNull = sharedIva != null ? sharedIva : ZERO;
        final BigDecimal projectedIvaNotNull = projectedIva != null ? projectedIva : ZERO;
        businessLogger.info("[IVAs] for CNEC id: {} and vertex id: {}, projected IVA = [{}], shared IVA = [{}]", branchId, vertexIdAsString, projectedIvaNotNull, sharedIvaNotNull);
        return sharedIvaNotNull.add(projectedIvaNotNull);
    }

    /**
     * Computes projected IVAs per CNEC and vertex
     * If presolved then IVA value is ZERO
     *
     * @return MultiKeyMap with keys: CNEC ID and vertex ID as Strings
     */
    public MultiKeyMap<String, BigDecimal> computeProjectedIvas() {
        final MultiKeyMap<String, BigDecimal> projectedIvasByCnec = new MultiKeyMap<>();
        verticesToFrenchCnecs.forEach(vfc -> {
            final Vertex vertex = vfc.vertex();
            final DichotomyResult<RaoSuccessResponse> dichotomyResult = raoResultByVertex.get(vertex);
            vfc.frenchCnecs().forEach(cnec -> projectedIvasByCnec.put(cnec.branchId(), vertexIdToString(vertex), getProjectedIva(cnec, dichotomyResult, vertex)));
        });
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
        verticesToFrenchCnecs.forEach(vfc -> {
            final Vertex vertex = vfc.vertex();
            final DichotomyResult<RaoSuccessResponse> dichotomyResult = raoResultByVertex.get(vertex);
            vfc.frenchCnecs().forEach(cnec -> fillWithSharedIvas(projectedIvas, cnec, vertex, dichotomyResult, sharedIvasByCnec));
        });
        return sharedIvasByCnec;
    }

    private void fillWithSharedIvas(final MultiKeyMap<String, BigDecimal> projectedIvas,
                                    final CnecRamBranchData cnec,
                                    final Vertex vertex,
                                    final DichotomyResult<RaoSuccessResponse> dichotomyResult,
                                    final MultiKeyMap<String, BigDecimal> sharedIvasByCnec) {
        final String vertexIdAsString = vertexIdToString(vertex);
        final BigDecimal sharedIvaValue = getSharedIvaValue(cnec, vertex, dichotomyResult, projectedIvas.get(cnec.branchId(), vertexIdAsString));
        sharedIvasByCnec.put(cnec.branchId(), vertexIdAsString, sharedIvaValue);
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
