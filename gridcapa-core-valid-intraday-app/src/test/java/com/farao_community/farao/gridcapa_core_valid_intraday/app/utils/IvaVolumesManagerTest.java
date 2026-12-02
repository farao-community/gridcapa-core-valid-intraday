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
import com.farao_community.farao.rao_runner.api.resource.RaoSuccessResponse;
import org.apache.commons.collections4.map.MultiKeyMap;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.TestUtils.getTestCnecRamIvas;
import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.TestUtils.getTestVertices;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IvaVolumesManagerTest {

    @Test
    void computeTotalIvasTest() {
        final DichotomyResult<RaoSuccessResponse> dichotomoyResult = mock(DichotomyResult.class);
        final DichotomyStepResult<RaoSuccessResponse> dichotomyStepResult = mock(DichotomyStepResult.class);
        when(dichotomoyResult.getLowestInvalidStep()).thenReturn(dichotomyStepResult);
        when(dichotomoyResult.getHighestValidStepValue()).thenReturn(0.5);
        final CoreHubsConfiguration coreHubsConfig = new TestUtils.TestCoreHubReducedRealConf();
        final List<Vertex> testVertices = getTestVertices();
        final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResults = testVertices.stream().collect(Collectors.toMap(vertex -> vertex, vertex -> dichotomoyResult));
        IvaVolumesManager ivaVolumesManager = new IvaVolumesManager(raoResults, getTestCnecRamIvas(), coreHubsConfig);

        final Map<String, BigDecimal> totalIvas = ivaVolumesManager.computeTotalIvas();
        for (final Vertex v : testVertices) {
            assertThat(totalIvas.get("id1")).isBetween(BigDecimal.valueOf(1600), BigDecimal.valueOf(1650));
            assertThat(totalIvas.get("id2")).isBetween(BigDecimal.valueOf(2900), BigDecimal.valueOf(3000));
            assertThat(totalIvas.get("id3")).isBetween(BigDecimal.valueOf(4500), BigDecimal.valueOf(4510));
        }
    }

    @Test
    void computeTotalIvasAtZeroTest() {
        final DichotomyResult<RaoSuccessResponse> dichotomoyResult = mock(DichotomyResult.class);
        when(dichotomoyResult.getHighestValidStepValue()).thenReturn(1.0);
        final CoreHubsConfiguration coreHubsConfig = new TestUtils.TestCoreHubReducedRealConf();
        final List<Vertex> testVertices = getTestVertices();
        final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResults = testVertices.stream().collect(Collectors.toMap(vertex -> vertex, vertex -> dichotomoyResult));
        IvaVolumesManager ivaVolumesManager = new IvaVolumesManager(raoResults, getTestCnecRamIvas(), coreHubsConfig);

        final Map<String, BigDecimal> totalIvas = ivaVolumesManager.computeTotalIvas();
        for (final Vertex v : testVertices) {
            assertThat(totalIvas.get("id1")).isZero();
            assertThat(totalIvas.get("id2")).isZero();
            assertThat(totalIvas.get("id3")).isZero();
        }
    }

    @Test
    void computeProjectedIvasTest() {
        final DichotomyResult<RaoSuccessResponse> dichotomoyResult = mock(DichotomyResult.class);
        final DichotomyStepResult<RaoSuccessResponse> dichotomyStepResult = mock(DichotomyStepResult.class);
        when(dichotomoyResult.getLowestInvalidStep()).thenReturn(dichotomyStepResult);

        final CoreHubsConfiguration coreHubsConfig = new TestUtils.TestCoreHubReducedRealConf();
        final List<Vertex> testVertices = getTestVertices();
        final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResults = testVertices.stream().collect(Collectors.toMap(vertex -> vertex, vertex -> dichotomoyResult));
        IvaVolumesManager ivaVolumesManager = new IvaVolumesManager(raoResults, getTestCnecRamIvas(), coreHubsConfig);

        final MultiKeyMap<String, BigDecimal> projectedIvas = ivaVolumesManager.computeProjectedIvas();
        for (final Vertex v : testVertices) {
            assertThat(projectedIvas.get("id1", String.valueOf(v.vertexId()))).isZero();
            assertThat(projectedIvas.get("id2", String.valueOf(v.vertexId()))).isZero();
            assertThat(projectedIvas.get("id3", String.valueOf(v.vertexId()))).isNotZero();
        }
    }

    @Test
    void computeProjectedIvasAllZeroTest() {
        final DichotomyResult<RaoSuccessResponse> dichotomoyResult = mock(DichotomyResult.class);

        final CoreHubsConfiguration coreHubsConfig = new TestUtils.TestCoreHubReducedRealConf();
        final List<Vertex> testVertices = getTestVertices();
        final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResults = testVertices.stream().collect(Collectors.toMap(vertex -> vertex, vertex -> dichotomoyResult));
        IvaVolumesManager ivaVolumesManager = new IvaVolumesManager(raoResults, getTestCnecRamIvas(), coreHubsConfig);

        final MultiKeyMap<String, BigDecimal> projectedIvas = ivaVolumesManager.computeProjectedIvas();
        for (final Vertex v : testVertices) {
            assertThat(projectedIvas.get("id1", String.valueOf(v.vertexId()))).isZero();
            assertThat(projectedIvas.get("id2", String.valueOf(v.vertexId()))).isZero();
            assertThat(projectedIvas.get("id3", String.valueOf(v.vertexId()))).isZero();
        }
    }

    @Test
    void computeSharedIvasTest() {
        final DichotomyResult<RaoSuccessResponse> dichotomoyResult = mock(DichotomyResult.class);
        when(dichotomoyResult.getHighestValidStepValue()).thenReturn(0.5);
        final DichotomyStepResult<RaoSuccessResponse> dichotomyStepResult = mock(DichotomyStepResult.class);
        when(dichotomoyResult.getLowestInvalidStep()).thenReturn(dichotomyStepResult);
        final CoreHubsConfiguration coreHubsConfig = new TestUtils.TestCoreHubReducedRealConf();
        final List<Vertex> testVertices = getTestVertices();
        final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResults = testVertices.stream().collect(Collectors.toMap(vertex -> vertex, vertex -> dichotomoyResult));
        IvaVolumesManager ivaVolumesManager = new IvaVolumesManager(raoResults, getTestCnecRamIvas(), coreHubsConfig);

        final MultiKeyMap<String, BigDecimal> sharedIvas = ivaVolumesManager.computeSharedIvas(ivaVolumesManager.computeProjectedIvas());
        for (final Vertex v : testVertices) {
            assertThat(sharedIvas.get("id1", String.valueOf(v.vertexId()))).isBetween(BigDecimal.valueOf(1500), BigDecimal.valueOf(1700));
            assertThat(sharedIvas.get("id2", String.valueOf(v.vertexId()))).isBetween(BigDecimal.valueOf(2700), BigDecimal.valueOf(3000));
            assertThat(sharedIvas.get("id3", String.valueOf(v.vertexId()))).isBetween(BigDecimal.valueOf(100), BigDecimal.valueOf(300));
        }
    }

    @Test
    void computeSharedIvasNoIvaTest() {
        final DichotomyResult<RaoSuccessResponse> dichotomoyResult = mock(DichotomyResult.class);
        when(dichotomoyResult.getHighestValidStepValue()).thenReturn(1.0);
        final CoreHubsConfiguration coreHubsConfig = new TestUtils.TestCoreHubReducedRealConf();
        final List<Vertex> testVertices = getTestVertices();
        final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResults = testVertices.stream().collect(Collectors.toMap(vertex -> vertex, vertex -> dichotomoyResult));
        IvaVolumesManager ivaVolumesManager = new IvaVolumesManager(raoResults, getTestCnecRamIvas(), coreHubsConfig);

        final MultiKeyMap<String, BigDecimal> sharedIvas = ivaVolumesManager.computeSharedIvas(ivaVolumesManager.computeProjectedIvas());
        for (final Vertex v : testVertices) {
            assertThat(sharedIvas.get("id1", String.valueOf(v.vertexId()))).isZero();
            assertThat(sharedIvas.get("id2", String.valueOf(v.vertexId()))).isZero();
            assertThat(sharedIvas.get("id3", String.valueOf(v.vertexId()))).isZero();
        }
    }

    @Test
    void computeSharedIvasNoValidStepTest() {
        final DichotomyResult<RaoSuccessResponse> dichotomoyResult = mock(DichotomyResult.class);
        when(dichotomoyResult.getHighestValidStepValue()).thenReturn(Double.NaN);
        final CoreHubsConfiguration coreHubsConfig = new TestUtils.TestCoreHubReducedRealConf();
        final List<Vertex> testVertices = getTestVertices();
        final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResults = testVertices.stream().collect(Collectors.toMap(vertex -> vertex, vertex -> dichotomoyResult));
        IvaVolumesManager ivaVolumesManager = new IvaVolumesManager(raoResults, getTestCnecRamIvas(), coreHubsConfig);

        final MultiKeyMap<String, BigDecimal> sharedIvas = ivaVolumesManager.computeSharedIvas(ivaVolumesManager.computeProjectedIvas());
        for (final Vertex v : testVertices) {
            assertThat(sharedIvas.get("id1", String.valueOf(v.vertexId()))).isZero();
            assertThat(sharedIvas.get("id2", String.valueOf(v.vertexId()))).isZero();
            assertThat(sharedIvas.get("id3", String.valueOf(v.vertexId()))).isZero();
        }
    }
}
