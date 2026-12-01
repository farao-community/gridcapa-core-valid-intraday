/*
 * Copyright (c) 2025, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.services;

import com.farao_community.farao.gridcapa_core_valid_commons.vertex.Vertex;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.exception.CoreValidIntradayInvalidDataException;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.resource.CoreValidIntradayFileResource;
import com.farao_community.gridcapa_core_valid_intraday.xsd.f645.FlowBasedDomainDocument;
import com.powsybl.glsk.api.GlskDocument;
import com.powsybl.glsk.ucte.UcteGlskDocument;
import com.powsybl.iidm.network.Network;
import com.powsybl.openrao.data.crac.io.fbconstraint.FbConstraintCreationContext;
import com.powsybl.openrao.data.refprog.referenceprogram.ReferenceProgram;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.CoreValidIntradayConstants.FRENCH_TSO_EIC;
import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.TestUtils.createFileResource;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * @author Amira Kahya {@literal <amira.kahya at rte-france.com>}
 */
@SpringBootTest
class FileImporterTest {

    @Mock
    private UrlValidationService urlValidationService;

    @Autowired
    private FileImporter fileImporter;
    private static final OffsetDateTime TEST_DATE_TIME = OffsetDateTime.parse("2021-07-22T22:30Z");

    @Test
    void shouldImportReferenceProgramAndComputeGlobalNetPositions() {
        final CoreValidIntradayFileResource refProgFile = createFileResource("refprog", Objects.requireNonNull(getClass().getResource("/20210723-FID2-632-v2-10V1001C--00264T-to-10V1001C--00085T.xml")));
        final ReferenceProgram referenceProgram = fileImporter.importReferenceProgram(refProgFile, TEST_DATE_TIME);
        assertEquals(-50, referenceProgram.getGlobalNetPosition(FRENCH_TSO_EIC));
        assertEquals(-1325, referenceProgram.getGlobalNetPosition("10YCB-GERMANY--8"));
        assertEquals(225, referenceProgram.getGlobalNetPosition("10YNL----------L"));
        assertEquals(1150, referenceProgram.getGlobalNetPosition("10YBE----------2"));
    }

    @Test
    void importReferenceProgramShouldThrowCoreValidIntradayInvalidDataException() throws Exception {

        final CoreValidIntradayFileResource refProgFile = createFileResource("refprog", new URI("https://example.com/refprog.xml").toURL());

        when(urlValidationService.openUrlStream(anyString())).thenThrow(new CoreValidIntradayInvalidDataException("Connection failed"));

        CoreValidIntradayInvalidDataException exception = assertThrows(
                CoreValidIntradayInvalidDataException.class,
                () -> fileImporter.importReferenceProgram(refProgFile, TEST_DATE_TIME)
        );

        assertTrue(exception.getMessage().contains("Cannot import refprog file from URL"));
    }

    @Test
    void shouldImportVerticesFromCoreHubSettings() {
        final CoreValidIntradayFileResource verticesFile = createFileResource("vertex", Objects.requireNonNull(getClass().getResource("/fake-vertice.csv")));
        final List<Vertex> vertices = fileImporter.importVertices(verticesFile);
        assertThat(vertices)
                .isNotNull()
                .hasSize(4);
        final Vertex vertex = vertices.getFirst();
        assertThat(vertex.vertexId()).isEqualTo(1);
        final Map<String, Integer> entries = Map.of(
                "FR", 11,
                "BE", 111,
                "BE_AL", 0,
                "DE", 1111,
                "DE_AL", 0
        );
        final Map<String, Integer> positions = vertex.coordinates();
        assertThat(positions)
                .hasSize(5)
                .containsExactlyInAnyOrderEntriesOf(entries);
    }

    @Test
    void importVerticeShouldThrowCoreValidIntradayInvalidDataException() throws Exception {

        final CoreValidIntradayFileResource verticesFile = createFileResource("vertices", new URI("https://example.com/vertice.csv").toURL());

        when(urlValidationService.openUrlStream(anyString())).thenThrow(new CoreValidIntradayInvalidDataException("Connection failed"));

        Assertions.assertThatExceptionOfType(CoreValidIntradayInvalidDataException.class)
                .isThrownBy(() -> fileImporter.importVertices(verticesFile))
                .withMessage("Cannot import vertices file from URL 'https://example.com/vertice.csv'");
    }

    @Test
    void importGlskTest() {
        final CoreValidIntradayFileResource glskFile = createFileResource("glsk", Objects.requireNonNull(getClass().getResource("/gsk-document-05.xml")));
        final GlskDocument glskDocument = fileImporter.importGlskFile(glskFile);
        assertEquals(1, ((UcteGlskDocument) glskDocument).getListGlskSeries().size());
        assertEquals(1, glskDocument.getGlskPoints("aaaaa").size());
    }

    @Test
    void importMergedCnec() {
        final Network network = Network.read("20210723_0030.uct", getClass().getResourceAsStream("/20210723_0030.uct"));
        final CoreValidIntradayFileResource crac = createFileResource("mergedCnec", Objects.requireNonNull(getClass().getResource("/20210723-F666.xml")));
        final FbConstraintCreationContext fbConstraintCreationContext = fileImporter.importMergedCnec(crac, network, TEST_DATE_TIME);
        assertNotNull(fbConstraintCreationContext.getCrac());
    }

    @Test
    void importCnecRamFileTest() {
        final CoreValidIntradayFileResource cnecRamFile = createFileResource("cnecRam", Objects.requireNonNull(getClass().getResource("/20250921-0000-FID2-645-INIT_VIRG_REFBAL_PRES_FBPARAMS-v3.xml")));
        final FlowBasedDomainDocument flowBasedDomainDocument = fileImporter.importCnecRamFile(cnecRamFile);
        assertNotNull(flowBasedDomainDocument);
        assertEquals(1, flowBasedDomainDocument.getFlowBasedDomainTimeSeries().size());
        assertEquals("2025-09-20T22:00Z/2025-09-20T23:00Z", flowBasedDomainDocument.getFlowBasedDomainTimeInterval().getV());
    }

    @Test
    void importCnecRamFileThrowExceptionWhenInvalidXmlFile() {
        final CoreValidIntradayFileResource cnecRamFile = createFileResource("cnecRam", Objects.requireNonNull(getClass().getResource("/cnecRam-invalid.xml")));
        final CoreValidIntradayInvalidDataException exception = assertThrows(
                CoreValidIntradayInvalidDataException.class,
                () -> fileImporter.importCnecRamFile(cnecRamFile)
        );
        assertTrue(exception.getMessage().contains("Cannot import cnecRam file"));

    }

    @Test
    void importAggregatedScheduleFileTest() {
        final CoreValidIntradayFileResource aggregatedScheduleFile = createFileResource("aggregatedSchedule", Objects.requireNonNull(getClass().getResource("/DA_agregated_schedule_20251014_003.xml")));

        final BigDecimal frNetPositionForFirstTs = fileImporter.importAggregatedScheduleFile(aggregatedScheduleFile, OffsetDateTime.parse("2025-10-13T22:30Z"));
        final BigDecimal frNetPositionForSecondTs = fileImporter.importAggregatedScheduleFile(aggregatedScheduleFile, OffsetDateTime.parse("2025-10-13T23:30Z"));

        assertNotNull(frNetPositionForFirstTs);
        assertNotNull(frNetPositionForSecondTs);
        assertEquals(new BigDecimal("-15.500"), frNetPositionForFirstTs);
        assertEquals(new BigDecimal("-9.000"), frNetPositionForSecondTs);
    }

    @Test
    void importAggregatedScheduleFileWithMultipleTimeSeriesTest() {
        final CoreValidIntradayFileResource aggregatedScheduleMultipleTimeSeries = createFileResource("aggregatedSchedule", Objects.requireNonNull(getClass().getResource("/DA_agregated_schedule_20251014_003_multiple_timeseries.xml")));
        final BigDecimal frNetPositionForFirstTs = fileImporter.importAggregatedScheduleFile(aggregatedScheduleMultipleTimeSeries, OffsetDateTime.parse("2025-10-13T22:30Z"));
        final BigDecimal frNetPositionForSecondTs = fileImporter.importAggregatedScheduleFile(aggregatedScheduleMultipleTimeSeries, OffsetDateTime.parse("2025-10-13T23:30Z"));

        assertEquals(new BigDecimal("-20.000"), frNetPositionForFirstTs);
        assertEquals(new BigDecimal("-9.000"), frNetPositionForSecondTs);

    }

    @Test
    void importNetworkTest() {
        final CoreValidIntradayFileResource networkFile = createFileResource("network", Objects.requireNonNull(getClass().getResource("/20210723_0030.uct")));
        final Network network = fileImporter.importNetwork(networkFile);
        assertThat(network).isNotNull();
    }

    @Test
    void getFileNameFromUrlTest() {
        final String filename = "filename.txt";
        final String filenameFromUrl = fileImporter.getFilenameFromUrl("http://my.test.domain/directory/" + filename);
        assertThat(filenameFromUrl).isEqualTo(filename);
    }

    @Test
    void getFileNameFromUrlTestKO() {
        final String filename = "filename.txt";
        assertThatThrownBy(() -> fileImporter.getFilenameFromUrl("invalidUrl/" + filename))
                .hasMessage("URL is invalid: invalidUrl/filename.txt")
                .doesNotThrowAnyExceptionExcept(CoreValidIntradayInvalidDataException.class);
    }
}
