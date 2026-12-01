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
import com.farao_community.farao.gridcapa_core_valid_intraday.api.exception.CoreValidIntradayInvalidDataException;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.resource.CoreValidIntradayFileResource;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.CoreValidIntradayTaskParameters;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.entities.Season;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.repositories.NetPositionHistoryRepository;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.ComputeUtils;
import com.powsybl.iidm.network.Country;
import com.powsybl.iidm.network.Generator;
import com.powsybl.iidm.network.Load;
import com.powsybl.iidm.network.Network;
import com.powsybl.iidm.network.Substation;
import com.powsybl.iidm.network.Terminal;
import com.powsybl.iidm.network.VoltageLevel;
import com.powsybl.openrao.data.refprog.referenceprogram.ReferenceProgram;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.stubbing.Answer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.TestUtils.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class PrefilterVerticesTest {

    @Autowired
    private PrefilterVertices prefilterVertices;

    @Autowired
    private FileImporter fileImporter;

    @Autowired
    private CoreHubsConfiguration coreHubsConfiguration;

    @Autowired
    private NetPositionHistoryRepository netPositionHistoryRepository;

    private static final OffsetDateTime TEST_DATE_TIME = OffsetDateTime.parse("2021-07-22T22:30Z");

    @BeforeEach
    void setup() {
        final List<CoreHub> coreHubs = coreHubsConfiguration.getCoreHubs();
        netPositionHistoryRepository.saveAll(createNphsFromSeason(Season.SUMMER, coreHubs));
        testVertices = getTestVertices();
        testEmptyNetwork = getTestEmptyNetwork();
        globalNetPositions = getGlobalNetPositions();
        parametersMaxSelect2 = getTestCoreValidIntradayTaskParametersMaxSelect2();
    }

    @AfterEach
    void tearDown() {
        netPositionHistoryRepository.deleteAll();
    }

    private List<Vertex> testVertices;
    private Network testEmptyNetwork;
    private Map<String, Double> globalNetPositions;
    private CoreValidIntradayTaskParameters parametersMaxSelect2;

    @Test
    void lessVerticesThanMaxTest() {
        //less vertices than max selected vertices: should return entry
        final List<Vertex> verticesResult1 = prefilterVertices.prefilterVertices(TEST_DATE_TIME, globalNetPositions, testEmptyNetwork, testVertices, getTestCoreValidIntradayTaskParameters());
        Assertions.assertThat(verticesResult1)
                .isEqualTo(testVertices);
    }

    @Test
    void testNoSeasonData() {
        //first prefilter ko: no season data

        final OffsetDateTime winterDate = OffsetDateTime.parse("2021-12-31T22:30Z");
        Assertions.assertThatExceptionOfType(CoreValidIntradayInvalidDataException.class)
                .isThrownBy(() -> prefilterVertices.prefilterVertices(winterDate, globalNetPositions, testEmptyNetwork, testVertices, parametersMaxSelect2))
                .withMessage("CoreHub configuration for net position history missing for hub : Belgique");
    }

    @Test
    void testFirstPrefilterOkButSecondNoGenerators() {
        //first prefilter ok but second prefilter no generators
        final List<Vertex> verticesNoGen = prefilterVertices.prefilterVertices(TEST_DATE_TIME, globalNetPositions, testEmptyNetwork, testVertices, parametersMaxSelect2);
        Assertions.assertThat(verticesNoGen)
                .isEqualTo(testVertices);
    }

    @Test
    void testFirstPrefilterOkButSecondNoLoads() {
        //first prefilter ok but second prefilter no loads
        final Network testEmptyNetworkWithCountryBE = getTestEmptyNetworkWithCountryGenerator(Country.BE);
        final List<Vertex> verticesNoLoad = prefilterVertices.prefilterVertices(TEST_DATE_TIME, globalNetPositions, testEmptyNetworkWithCountryBE, testVertices, parametersMaxSelect2);
        Assertions.assertThat(verticesNoLoad)
                .isEqualTo(testVertices);
    }

    @Test
    void testBothFiltersOkButLessThanMaxParam() {
        //both filters ok but less than max selected vertices param
        final List<Vertex> verticesResult2 = prefilterVertices.prefilterVertices(TEST_DATE_TIME, globalNetPositions, getTestNetwork(), testVertices, getTestCoreValidIntradayTaskParameters());
        Assertions.assertThat(verticesResult2)
                .isEqualTo(testVertices);
    }

    @Test
    void testBothFiltersOk() {
        //both filters ok
        final List<Vertex> verticesResult3 = prefilterVertices.prefilterVertices(TEST_DATE_TIME, globalNetPositions, getTestNetwork(), testVertices, parametersMaxSelect2);
        Assertions.assertThat(verticesResult3)
                .hasSize(4);
        Assertions.assertThat(verticesResult3.stream().map(Vertex::vertexId).toList())
                .containsExactly(1, 2, 3, 7);
    }

    @Test
    void testHistFiltersOff() {
        final List<Vertex> verticesResult3 = prefilterVertices.prefilterVertices(TEST_DATE_TIME, globalNetPositions, getTestNetwork(), testVertices, getTestCoreValidIntradayTaskParametersFilterHistOff());
        Assertions.assertThat(verticesResult3)
                .hasSize(5);
        Assertions.assertThat(verticesResult3.stream().map(Vertex::vertexId).toList())
                .containsExactly(1, 2, 3, 4, 7);
    }

    @Test
    void testHubCapFiltersOff() {
        final List<Vertex> verticesResult3 = prefilterVertices.prefilterVertices(TEST_DATE_TIME, globalNetPositions, getTestNetwork(), testVertices, getTestCoreValidIntradayTaskParametersFilterHubOff());
        Assertions.assertThat(verticesResult3)
                .hasSize(4);
        Assertions.assertThat(verticesResult3.stream().map(Vertex::vertexId).toList())
                .containsExactly(1, 2, 3, 7);
    }

    @Test
    void testAllFiltersOff() {
        final List<Vertex> verticesResult3 = prefilterVertices.prefilterVertices(TEST_DATE_TIME, globalNetPositions, getTestNetwork(), testVertices, getTestCoreValidIntradayTaskParametersBothFiltersOff());
        Assertions.assertThat(verticesResult3)
                .hasSize(7);
        Assertions.assertThat(verticesResult3.stream().map(Vertex::vertexId).toList())
                .containsExactly(1, 2, 3, 4, 5, 6, 7);
    }

    private List<Vertex> getTestVertices() {
        final CoreValidIntradayFileResource verticesFile = createFileResource("vertex", getClass().getResource("/fake-vertice-PrefilterTest.csv"));
        return fileImporter.importVertices(verticesFile);
    }

    private Map<String, Double> getGlobalNetPositions() {
        final CoreValidIntradayFileResource refProgFile = createFileResource("refprog", getClass().getResource("/20210723-FID2-632-v2-10V1001C--00264T-to-10V1001C--00085T.xml"));
        ReferenceProgram refProg =  fileImporter.importReferenceProgram(refProgFile, TEST_DATE_TIME);
        return ComputeUtils.getGlobalNetPositionsByEICode(refProg, coreHubsConfiguration.getCoreHubs());
    }

    private Network getTestNetwork() {
        final Network network = mock(Network.class);
        final List<Generator> gens = coreHubsConfiguration.getCoreHubs()
                .stream()
                .map(coreHub -> getGenerator(coreHub.country()))
                .toList();

        final List<Load> loads = coreHubsConfiguration.getCoreHubs()
                .stream()
                .map(coreHub -> getLoad(coreHub.country()))
                .toList();

        when(network.getGeneratorStream())
                .thenAnswer((Answer<Stream<Generator>>) invocation -> Stream.of(gens.toArray(new Generator[0])));
        when(network.getLoadStream())
                .thenAnswer((Answer<Stream<Load>>) invocation -> Stream.of(loads.toArray(new Load[0])));
        return network;
    }

    private Network getTestEmptyNetworkWithCountryGenerator(Country country) {
        final Network network = mock(Network.class);
        final Generator generator = getGenerator(country);
        when(network.getGeneratorStream()).thenAnswer((Answer<Stream<Generator>>) invocation -> Stream.of(generator));
        return network;
    }

    private static Generator getGenerator(final Country country) {
        final Generator generator = mock(Generator.class);
        when(generator.getMaxP()).thenReturn(2000.0);
        final Substation substation = mock(Substation.class);
        when(substation.getNullableCountry()).thenReturn(country);
        final VoltageLevel voltageLevel = mock(VoltageLevel.class);
        when(voltageLevel.getSubstation()).thenReturn(Optional.of(substation));
        final Terminal terminal = mock(Terminal.class);
        when(terminal.isConnected()).thenReturn(true);
        when(terminal.getVoltageLevel()).thenReturn(voltageLevel);
        when(generator.getTerminal()).thenReturn(terminal);
        return generator;
    }

    private static Load getLoad(final Country country) {
        final Load load = mock(Load.class);
        when(load.getP0()).thenReturn(500.0);
        final Substation substation = mock(Substation.class);
        when(substation.getNullableCountry()).thenReturn(country);
        final VoltageLevel voltageLevel = mock(VoltageLevel.class);
        when(voltageLevel.getSubstation()).thenReturn(Optional.of(substation));
        final Terminal terminal = mock(Terminal.class);
        when(terminal.isConnected()).thenReturn(true);
        when(terminal.getVoltageLevel()).thenReturn(voltageLevel);
        when(load.getTerminal()).thenReturn(terminal);
        return load;
    }

    private Network getTestEmptyNetwork() {
        return mock(Network.class);
    }
}
