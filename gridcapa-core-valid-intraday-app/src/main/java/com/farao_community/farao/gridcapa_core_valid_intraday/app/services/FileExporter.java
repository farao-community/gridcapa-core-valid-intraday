/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.services;

import com.farao_community.farao.gridcapa_core_valid_intraday.api.exception.CoreValidIntradayInternalException;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.resource.IvasByCnecForTimestamp;
import com.farao_community.farao.minio_adapter.starter.MinioAdapter;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.powsybl.commons.datasource.MemDataSource;
import com.powsybl.commons.report.ReportNode;
import com.powsybl.iidm.network.Network;
import com.powsybl.openrao.data.crac.api.Crac;
import com.powsybl.openrao.raoapi.json.JsonRaoParameters;
import com.powsybl.openrao.raoapi.parameters.RaoParameters;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Properties;

import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.CoreValidIntradayConstants.IVA_BRANCH_JSON_FILE_NAME;
import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.CoreValidIntradayConstants.IVA_RESULT;
import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.CoreValidIntradayConstants.MINIO_DESTINATION_PATH_FORMAT;
import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.CoreValidIntradayConstants.MINIO_PATH_SEPARATOR;
import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.CoreValidIntradayConstants.XIIDM;

@Service
public class FileExporter {

    private static final String ARTIFACTS_S_PATH = "artifacts/%s";
    private static final String RAO_PARAMETERS_FILE_NAME = "raoParameters.json";
    private static final DateTimeFormatter NETWORK_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm_'network.xiidm'");
    private static final String TARGET_PROCESS = "CORE_VALID_INTRADAY";
    private static final String XIIDM_EXTENSION = "xiidm";
    private static final String JSON = "JSON";
    private static final String OUTPUT = "OUTPUT";

    private final MinioAdapter minioAdapter;

    public FileExporter(final MinioAdapter minioAdapter) {
        this.minioAdapter = minioAdapter;
    }

    public void saveIvaForTimestamp(final IvasByCnecForTimestamp totalIvas) {
        try (final InputStream ivaJson = new ByteArrayInputStream(ivaToJson(totalIvas))) {
            final OffsetDateTime timestamp = totalIvas.getTimestamp();
            final String outputPath = DateTimeFormatter.ofPattern(MINIO_DESTINATION_PATH_FORMAT).format(timestamp) + OUTPUT + MINIO_PATH_SEPARATOR + IVA_BRANCH_JSON_FILE_NAME;
            minioAdapter.uploadOutputForTimestamp(outputPath, ivaJson, TARGET_PROCESS, IVA_RESULT, timestamp);
        } catch (IOException e) {
            throw new CoreValidIntradayInternalException("Could not export IVA file", e);
        }
    }

    public void saveNetworkForTimestamp(final Network network,
                                        final OffsetDateTime targetDateTime) {
        try (final InputStream xiidm = getNetworkInputStreamInXiidmFormat(network)) {
            minioAdapter.uploadArtifactForTimestamp(XIIDM + MINIO_PATH_SEPARATOR + NETWORK_FORMATTER.format(targetDateTime), xiidm, TARGET_PROCESS, "", targetDateTime);
        } catch (IOException e) {
            throw new CoreValidIntradayInternalException("Could not export network XIIDM file", e);
        }
    }

    public String saveNetworkInArtifact(final Network network,
                                        final String networkFilePath,
                                        final String fileType,
                                        final OffsetDateTime processTargetDateTime) {
        try (final InputStream is = getNetworkInputStreamInXiidmFormat(network)) {
            minioAdapter.uploadArtifactForTimestamp(networkFilePath, is, TARGET_PROCESS, fileType, processTargetDateTime);
        } catch (IOException e) {
            throw new CoreValidIntradayInternalException("Error while trying to save network into artifact", e);
        }
        return minioAdapter.generatePreSignedUrl(networkFilePath);
    }

    private InputStream getNetworkInputStreamInXiidmFormat(final Network network) throws IOException {
        final MemDataSource memDataSource = new MemDataSource();
        network.write(XIIDM, new Properties(), memDataSource);
        return memDataSource.newInputStream("", XIIDM_EXTENSION);
    }

    public String saveRaoParametersAndGetUrl(final RaoParameters raoParameters) {
        final ByteArrayOutputStream baos = new ByteArrayOutputStream();
        JsonRaoParameters.write(raoParameters, baos, ReportNode.NO_OP);
        final String raoParametersDestinationPath = String.format(ARTIFACTS_S_PATH, RAO_PARAMETERS_FILE_NAME);
        final ByteArrayInputStream inStream = new ByteArrayInputStream(baos.toByteArray());
        minioAdapter.uploadArtifact(raoParametersDestinationPath, inStream);
        return minioAdapter.generatePreSignedUrl(raoParametersDestinationPath);
    }

    public String saveCracInJsonFormat(final Crac crac,
                                       final OffsetDateTime timestamp) {
        final MemDataSource memDataSource = new MemDataSource();
        final String jsonCracFileName = String.format("crac_%s.json", removeIllegalCharacter(timestamp.toString()));
        try (final OutputStream os = memDataSource.newOutputStream(jsonCracFileName, false)) {
            crac.write(JSON, os);
        } catch (IOException e) {
            throw new CoreValidIntradayInternalException("Error while trying to save converted CRAC file.", e);
        }
        final String cracPath = String.format(ARTIFACTS_S_PATH, jsonCracFileName);
        try (final InputStream is = memDataSource.newInputStream(jsonCracFileName)) {
            minioAdapter.uploadArtifact(cracPath, is);
        } catch (IOException e) {
            throw new CoreValidIntradayInternalException("Error while trying to upload converted CRAC file.", e);
        }
        return minioAdapter.generatePreSignedUrl(cracPath);
    }

    private String removeIllegalCharacter(final String url) {
        return url.replace(":", "");
    }

    public String makeDestinationMinioPath(final OffsetDateTime offsetDateTime,
                                           final String fileType) {
        return DateTimeFormatter.ofPattern(MINIO_DESTINATION_PATH_FORMAT).format(offsetDateTime)
               + fileType + MINIO_PATH_SEPARATOR;
    }

    private byte[] ivaToJson(final IvasByCnecForTimestamp ivas) {
        final ObjectMapper objectMapper = new ObjectMapper();
        final ObjectWriter ow = objectMapper.writer().withDefaultPrettyPrinter();
        try {
            return ow.writeValueAsString(ivas).getBytes();
        } catch (final JsonProcessingException e) {
            throw new CoreValidIntradayInternalException("Error creating JSON from IVA CNEC data", e);
        }
    }
}
