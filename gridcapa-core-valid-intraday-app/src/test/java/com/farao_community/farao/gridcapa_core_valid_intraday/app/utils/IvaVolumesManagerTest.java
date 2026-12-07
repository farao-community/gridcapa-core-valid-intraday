/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.utils;

import com.farao_community.farao.dichotomy.api.results.DichotomyResult;
import com.farao_community.farao.dichotomy.api.results.DichotomyStepResult;
import com.farao_community.farao.gridcapa_core_valid_commons.core_hub.CoreHubsConfiguration;
import com.farao_community.farao.gridcapa_core_valid_commons.vertex.Vertex;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.resource.IvaByCnecAndVertex;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.resource.IvasByCnecAndVertexForTimestamp;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.VertexToFrenchCnecs;
import com.farao_community.farao.rao_runner.api.resource.RaoSuccessResponse;
import org.apache.commons.collections4.map.MultiKeyMap;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.IvaVolumesManager.getOrderedIvasByCnec;
import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.TestUtils.TEST_TIMESTAMP;
import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.TestUtils.getTestCnecRamIvas;
import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.TestUtils.getTestVertices;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IvaVolumesManagerTest {

    private static final List<com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.CnecRamBranchData> TEST_CNEC_RAM_IVAS = getTestCnecRamIvas();
    private static final Logger BUSINESS_LOGGER = mock(Logger.class);

    @Test
    void computeTotalIvasTest() {
        final DichotomyResult<RaoSuccessResponse> dichotomoyResult = mock(DichotomyResult.class);
        mockLowestInvalidStep(dichotomoyResult);
        mockHighestValid(dichotomoyResult, 0.5);
        final CoreHubsConfiguration coreHubsConfig = new TestUtils.TestCoreHubReducedRealConf();
        final List<Vertex> testVertices = getTestVertices();
        final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResults = testVertices.stream().collect(Collectors.toMap(vertex -> vertex, vertex -> dichotomoyResult));
        final List<VertexToFrenchCnecs> vfcs = testVertices.stream().map(v -> new VertexToFrenchCnecs(v, TEST_CNEC_RAM_IVAS)).toList();
        IvaVolumesManager ivaVolumesManager = new IvaVolumesManager(raoResults, vfcs, coreHubsConfig, BUSINESS_LOGGER);

        final MultiKeyMap<String, BigDecimal> totalIvas = ivaVolumesManager.computeTotalIvas();
        for (final Vertex v : testVertices) {
            assertValuesBetween(totalIvas.get("id1", getVertexIdAsString(v)), 1600, 1650);
            assertValuesBetween(totalIvas.get("id2", getVertexIdAsString(v)), 2900, 3000);
            assertValuesBetween(totalIvas.get("id3", getVertexIdAsString(v)), 4500, 4510);
        }
    }

    @Test
    void computeTotalIvasAtZeroTest() {
        final DichotomyResult<RaoSuccessResponse> dichotomoyResult = mock(DichotomyResult.class);
        mockHighestValid(dichotomoyResult, 1.0);
        final CoreHubsConfiguration coreHubsConfig = new TestUtils.TestCoreHubReducedRealConf();
        final List<Vertex> testVertices = getTestVertices();
        final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResults = testVertices.stream().collect(Collectors.toMap(vertex -> vertex, vertex -> dichotomoyResult));

        final List<VertexToFrenchCnecs> vfcs = testVertices.stream().map(v -> new VertexToFrenchCnecs(v, TEST_CNEC_RAM_IVAS)).toList();
        IvaVolumesManager ivaVolumesManager = new IvaVolumesManager(raoResults, vfcs, coreHubsConfig, BUSINESS_LOGGER);

        final MultiKeyMap<String, BigDecimal> totalIvas = ivaVolumesManager.computeTotalIvas();
        totalIvas.values().forEach(v -> assertThat(v).isZero());
    }

    @Test
    void computeTotalIvasNoValidTest() {
        final DichotomyResult<RaoSuccessResponse> dichotomoyResult = mock(DichotomyResult.class);
        when(dichotomoyResult.getHighestValidStepValue()).thenReturn(Double.NaN);
        mockLowestInvalidStep(dichotomoyResult);
        final CoreHubsConfiguration coreHubsConfig = new TestUtils.TestCoreHubReducedRealConf();
        final List<Vertex> testVertices = getTestVertices();
        final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResults = testVertices.stream().collect(Collectors.toMap(vertex -> vertex, vertex -> dichotomoyResult));
        final List<VertexToFrenchCnecs> vfcs = testVertices.stream().map(v -> new VertexToFrenchCnecs(v, TEST_CNEC_RAM_IVAS)).toList();
        IvaVolumesManager ivaVolumesManager = new IvaVolumesManager(raoResults, vfcs, coreHubsConfig, BUSINESS_LOGGER);

        final MultiKeyMap<String, BigDecimal> totalIvas = ivaVolumesManager.computeTotalIvas();
        for (final Vertex v : testVertices) {
            assertValuesBetween(totalIvas.get("id1", getVertexIdAsString(v)), 1750, 1800);
            assertValuesBetween(totalIvas.get("id2", getVertexIdAsString(v)), 3050, 3100);
            assertValuesBetween(totalIvas.get("id3", getVertexIdAsString(v)), 4300, 4350);
        }
    }

    @Test
    void computeProjectedIvasTest() {
        final DichotomyResult<RaoSuccessResponse> dichotomoyResult = mock(DichotomyResult.class);
        mockLowestInvalidStep(dichotomoyResult);

        final CoreHubsConfiguration coreHubsConfig = new TestUtils.TestCoreHubReducedRealConf();
        final List<Vertex> testVertices = getTestVertices();
        final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResults = testVertices.stream().collect(Collectors.toMap(vertex -> vertex, vertex -> dichotomoyResult));
        final List<VertexToFrenchCnecs> vfcs = testVertices.stream().map(v -> new VertexToFrenchCnecs(v, TEST_CNEC_RAM_IVAS)).toList();
        IvaVolumesManager ivaVolumesManager = new IvaVolumesManager(raoResults, vfcs, coreHubsConfig, BUSINESS_LOGGER);

        final MultiKeyMap<String, BigDecimal> projectedIvas = ivaVolumesManager.computeProjectedIvas();
        for (final Vertex v : testVertices) {
            assertThat(projectedIvas.get("id1", getVertexIdAsString(v))).isZero();
            assertThat(projectedIvas.get("id2", getVertexIdAsString(v))).isZero();
            assertThat(projectedIvas.get("id3", getVertexIdAsString(v))).isNotZero();
        }
    }

    private static String getVertexIdAsString(final Vertex v) {
        return String.valueOf(v.vertexId());
    }

    @Test
    void computeProjectedIvasAllZeroTest() {
        final DichotomyResult<RaoSuccessResponse> dichotomoyResult = mock(DichotomyResult.class);

        final CoreHubsConfiguration coreHubsConfig = new TestUtils.TestCoreHubReducedRealConf();
        final List<Vertex> testVertices = getTestVertices();
        final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResults = testVertices.stream().collect(Collectors.toMap(vertex -> vertex, vertex -> dichotomoyResult));
        final List<VertexToFrenchCnecs> vfcs = testVertices.stream().map(v -> new VertexToFrenchCnecs(v, TEST_CNEC_RAM_IVAS)).toList();
        IvaVolumesManager ivaVolumesManager = new IvaVolumesManager(raoResults, vfcs, coreHubsConfig, BUSINESS_LOGGER);

        final MultiKeyMap<String, BigDecimal> projectedIvas = ivaVolumesManager.computeProjectedIvas();

        projectedIvas.values().forEach(v -> assertThat(v).isZero());
    }

    @Test
    void computeSharedIvasTest() {
        final DichotomyResult<RaoSuccessResponse> dichotomoyResult = mock(DichotomyResult.class);
        mockHighestValid(dichotomoyResult, 0.5);
        mockLowestInvalidStep(dichotomoyResult);
        final CoreHubsConfiguration coreHubsConfig = new TestUtils.TestCoreHubReducedRealConf();
        final List<Vertex> testVertices = getTestVertices();
        final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResults = testVertices.stream().collect(Collectors.toMap(vertex -> vertex, vertex -> dichotomoyResult));
        final List<VertexToFrenchCnecs> vfcs = testVertices.stream().map(v -> new VertexToFrenchCnecs(v, TEST_CNEC_RAM_IVAS)).toList();
        IvaVolumesManager ivaVolumesManager = new IvaVolumesManager(raoResults, vfcs, coreHubsConfig, BUSINESS_LOGGER);

        final MultiKeyMap<String, BigDecimal> sharedIvas = ivaVolumesManager.computeSharedIvas(ivaVolumesManager.computeProjectedIvas());
        for (final Vertex v : testVertices) {
            assertValuesBetween(sharedIvas.get("id1", getVertexIdAsString(v)), 1500, 1700);
            assertValuesBetween(sharedIvas.get("id2", getVertexIdAsString(v)), 2700, 3000);
            assertValuesBetween(sharedIvas.get("id3", getVertexIdAsString(v)), 100, 300);
        }
    }

    private static void mockLowestInvalidStep(final DichotomyResult<RaoSuccessResponse> dichotomoyResult) {
        final DichotomyStepResult<RaoSuccessResponse> dichotomyStepResult = mock(DichotomyStepResult.class);
        when(dichotomoyResult.getLowestInvalidStep()).thenReturn(dichotomyStepResult);
    }

    @Test
    void computeSharedIvasNoIvaTest() {
        final DichotomyResult<RaoSuccessResponse> dichotomoyResult = mock(DichotomyResult.class);
        mockHighestValid(dichotomoyResult, 1.0);
        final CoreHubsConfiguration coreHubsConfig = new TestUtils.TestCoreHubReducedRealConf();
        final List<Vertex> testVertices = getTestVertices();
        final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResults = testVertices.stream().collect(Collectors.toMap(vertex -> vertex, vertex -> dichotomoyResult));
        final List<VertexToFrenchCnecs> vfcs = testVertices.stream().map(v -> new VertexToFrenchCnecs(v, TEST_CNEC_RAM_IVAS)).toList();
        IvaVolumesManager ivaVolumesManager = new IvaVolumesManager(raoResults, vfcs, coreHubsConfig, BUSINESS_LOGGER);

        final MultiKeyMap<String, BigDecimal> sharedIvas = ivaVolumesManager.computeSharedIvas(ivaVolumesManager.computeProjectedIvas());
        sharedIvas.values().forEach(v -> assertThat(v).isZero());
    }

    @Test
    void computeSharedIvasNoValidStepTest() {
        final DichotomyResult<RaoSuccessResponse> dichotomoyResult = mock(DichotomyResult.class);
        mockHighestValid(dichotomoyResult, Double.NaN);
        final CoreHubsConfiguration coreHubsConfig = new TestUtils.TestCoreHubReducedRealConf();
        final List<Vertex> testVertices = getTestVertices();
        final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResults = testVertices.stream().collect(Collectors.toMap(vertex -> vertex, vertex -> dichotomoyResult));
        final List<VertexToFrenchCnecs> vfcs = testVertices.stream().map(v -> new VertexToFrenchCnecs(v, TEST_CNEC_RAM_IVAS)).toList();
        IvaVolumesManager ivaVolumesManager = new IvaVolumesManager(raoResults, vfcs, coreHubsConfig, BUSINESS_LOGGER);

        final MultiKeyMap<String, BigDecimal> sharedIvas = ivaVolumesManager.computeSharedIvas(ivaVolumesManager.computeProjectedIvas());
        sharedIvas.values().forEach(v -> assertThat(v).isZero());
    }

    private static void assertValuesBetween(final BigDecimal totalIvas,
                                            final int min,
                                            final int max) {
        Assertions.assertThat(totalIvas).isBetween(BigDecimal.valueOf(min), BigDecimal.valueOf(max));
    }

    private static void mockHighestValid(final DichotomyResult<RaoSuccessResponse> dichotomoyResult,
                                         final double naN) {
        when(dichotomoyResult.getHighestValidStepValue()).thenReturn(naN);
    }

    @Test
    void getOrderedIvasByCnecTest() {
        final MultiKeyMap<String, BigDecimal> testMap = new MultiKeyMap<>();
        final IvaByCnecAndVertex iva1 = new IvaByCnecAndVertex("id1", "v1", BigDecimal.ONE);
        final IvaByCnecAndVertex iva2 = new IvaByCnecAndVertex("id2", "v2", BigDecimal.ZERO);
        final IvaByCnecAndVertex iva3 = new IvaByCnecAndVertex("id3", "v3", BigDecimal.TEN);
        final IvaByCnecAndVertex iva4 = new IvaByCnecAndVertex("id4", "v1", BigDecimal.ZERO);
        final IvaByCnecAndVertex iva5 = new IvaByCnecAndVertex("id5", "v2", BigDecimal.TEN);
        final IvaByCnecAndVertex iva6 = new IvaByCnecAndVertex("id6", "v3", BigDecimal.ONE);

        testMap.put(iva1.cnecId(), iva1.vertexId(), iva1.iva());
        testMap.put(iva2.cnecId(), iva2.vertexId(), iva2.iva());
        testMap.put(iva3.cnecId(), iva3.vertexId(), iva3.iva());
        testMap.put(iva4.cnecId(), iva4.vertexId(), iva4.iva());
        testMap.put(iva5.cnecId(), iva5.vertexId(), iva5.iva());
        testMap.put(iva6.cnecId(), iva6.vertexId(), iva6.iva());
        final IvasByCnecAndVertexForTimestamp orderedIvasByCnec = getOrderedIvasByCnec(testMap, TEST_TIMESTAMP);
        Assertions.assertThat(orderedIvasByCnec.getIvasByCnecAndVertex()).containsExactly(iva1, iva4, iva5, iva2, iva3, iva6);
    }
}
