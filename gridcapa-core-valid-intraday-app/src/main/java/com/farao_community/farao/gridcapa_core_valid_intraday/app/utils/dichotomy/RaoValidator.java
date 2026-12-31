/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.dichotomy;

import com.farao_community.farao.dichotomy.api.NetworkValidator;
import com.farao_community.farao.dichotomy.api.exceptions.ValidationException;
import com.farao_community.farao.dichotomy.api.results.DichotomyStepResult;
import com.farao_community.farao.gridcapa_core_valid_commons.vertex.Vertex;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.resource.CoreValidIntradayRequest;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.CnecRamBranchData;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.ShiftStudyPointData;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.services.FileExporter;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.services.FileImporter;
import com.farao_community.farao.rao_runner.api.resource.AbstractRaoResponse;
import com.farao_community.farao.rao_runner.api.resource.RaoFailureResponse;
import com.farao_community.farao.rao_runner.api.resource.RaoRequest;
import com.farao_community.farao.rao_runner.api.resource.RaoSuccessResponse;
import com.farao_community.farao.rao_runner.starter.RaoRunnerClient;
import com.powsybl.iidm.network.Network;
import com.powsybl.openrao.commons.Unit;
import com.powsybl.openrao.data.crac.api.Crac;
import com.powsybl.openrao.data.crac.api.cnec.FlowCnec;
import com.powsybl.openrao.data.raoresult.api.RaoResult;
import com.powsybl.openrao.data.raoresult.api.extension.FlowResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public class RaoValidator implements NetworkValidator<RaoSuccessResponse> {
    private static final Logger LOGGER = LoggerFactory.getLogger(RaoValidator.class);

    private final CoreValidIntradayRequest coreValidIntradayRequest;
    private final List<CnecRamBranchData> frenchCnecs;
    private final BigDecimal chargeRateLimit;
    private final Vertex vertex;
    private final FileImporter fileImporter;
    private final FileExporter fileExporter;
    private final RaoRunnerClient raoRunnerClient;
    private final Crac crac;
    private final String jsonCracUrl;
    private final String raoParametersUrl;
    private final Logger businessLogger;
    private static final String ARTIFACTS = "ARTIFACTS";
    private int variantCounter = 0;

    public RaoValidator(final CoreValidIntradayRequest coreValidIntradayRequest,
                        final List<CnecRamBranchData> frenchCnecs,
                        final BigDecimal chargeRateLimit,
                        final Vertex vertex,
                        final FileImporter fileImporter,
                        final FileExporter fileExporter,
                        final RaoRunnerClient raoRunnerClient,
                        final ShiftStudyPointData shiftStudyPointData,
                        final Logger businessLogger) {
        this.fileImporter = fileImporter;
        this.frenchCnecs = frenchCnecs;
        this.chargeRateLimit = chargeRateLimit;
        this.vertex = vertex;
        this.fileExporter = fileExporter;
        this.raoRunnerClient = raoRunnerClient;
        this.coreValidIntradayRequest = coreValidIntradayRequest;
        this.crac = shiftStudyPointData.crac();
        this.jsonCracUrl = shiftStudyPointData.jsonCracUrl();
        this.raoParametersUrl = shiftStudyPointData.raoParametersUrl();
        this.businessLogger = businessLogger;
    }

    @Override
    public DichotomyStepResult<RaoSuccessResponse> validateNetwork(final Network network,
                                                                   final DichotomyStepResult<RaoSuccessResponse> lastDichotomyStepResult) throws ValidationException {
        final String scaledNetworkDirPath = generateScaledNetworkDirPath(network);
        final String scaledNetworkName = network.getNameOrId() + ".xiidm";
        final String networkPresignedUrl = fileExporter.saveNetworkInArtifact(network, scaledNetworkDirPath + scaledNetworkName, "", coreValidIntradayRequest.getTimestamp());
        final RaoRequest raoRequest = buildRaoRequest(networkPresignedUrl, "CORE/VALID/IDCC/" + scaledNetworkDirPath);
        try {
            businessLogger.info("[RAO STEP START]");
            LOGGER.info("RAO request sent: {}", raoRequest);
            final AbstractRaoResponse abstractRaoResponse = raoRunnerClient.runRao(raoRequest);
            LOGGER.info("RAO response received: {}", abstractRaoResponse);
            if (abstractRaoResponse.isRaoFailed()) {
                final RaoFailureResponse failureResponse = (RaoFailureResponse) abstractRaoResponse;
                final String errorMessage = failureResponse.getErrorMessage();
                businessLogger.warn("RAO validation failed: {}", errorMessage);
                throw new ValidationException(errorMessage);
            }

            final RaoSuccessResponse raoResponse = (RaoSuccessResponse) abstractRaoResponse;
            final RaoResult raoResult = fileImporter.importRaoResult(raoResponse.getRaoResultFileUrl(), fileImporter.importCracFromJson(raoResponse.getCracFileUrl(), network));
            final DichotomyStepResult<RaoSuccessResponse> raoSuccessResponse = DichotomyStepResult.fromNetworkValidationResult(raoResult, raoResponse);
            final boolean raoSuccessResponseValid = raoSuccessResponse.isValid();
            businessLogger.info("[RAO STEP END] : is valid [{}], reason invalid: {}",
                                raoSuccessResponseValid, raoSuccessResponse.getReasonInvalid());
            if (raoSuccessResponseValid && isChargeRateLimitUnsecure(raoSuccessResponse)) {
                businessLogger.warn("[CHARGE RATE] Maximum charge rate limit {}%, has been overpassed", chargeRateLimit);
                throw new ValidationException("Charge rate limit overpassed");
            }
            businessLogger.info("[CHARGE RATE] Maximum charge rate is respected");
            return raoSuccessResponse;
        } catch (RuntimeException e) {
            throw new ValidationException("RAO run failed", e);
        }
    }

    private boolean isChargeRateLimitUnsecure(final DichotomyStepResult<RaoSuccessResponse> raoSuccessResponse) {
        return frenchCnecs.stream().anyMatch(isCnecUnsecure(raoSuccessResponse));
    }

    private Predicate<CnecRamBranchData> isCnecUnsecure(final DichotomyStepResult<RaoSuccessResponse> raoSuccessResponse) {
        return cnec -> {

            // TODO on a une exception ici car le crac ne contient pas de flowcnec correspondant à la cnec en entrée parfois ....
            // pour contrer ça pour le moment j'ai mis un optionnel : si absent on considere la situaation secure !

            final Optional<FlowCnec> flowCnecOpt = crac.getFlowCnecs().stream().filter(fc -> fc.getId().startsWith(cnec.branchId()))
                    .findFirst();
            if (flowCnecOpt.isPresent()) {
                final FlowCnec flowCnec = flowCnecOpt.get();
                final BigDecimal ram = getMarginRam(raoSuccessResponse, flowCnec);
                final BigDecimal fMax = BigDecimal.valueOf(cnec.fMax());
                final BigDecimal chargeRate = ram.subtract(fMax).abs().multiply(BigDecimal.valueOf(100));
                return chargeRate.compareTo(chargeRateLimit.multiply(fMax)) > 0;
            } else {
                return false;
            }
        };
    }

    private static BigDecimal getMarginRam(final DichotomyStepResult<RaoSuccessResponse> raoSuccessResponse,
                                           final FlowCnec flowCnec) {
        final FlowResult flowResult = raoSuccessResponse.getRaoResult().getExtension(FlowResult.class);
        return BigDecimal.valueOf(flowResult.getMargin(flowCnec.getState().getInstant(), flowCnec, Unit.MEGAWATT));
    }

    private RaoRequest buildRaoRequest(final String networkPresignedUrl,
                                       final String scaledNetworkDirPath) {
        return new RaoRequest.RaoRequestBuilder()
                .withId(coreValidIntradayRequest.getId())
                .withRunId(coreValidIntradayRequest.getCurrentRunId())
                .withNetworkFileUrl(networkPresignedUrl)
                .withCracFileUrl(jsonCracUrl)
                .withRaoParametersFileUrl(raoParametersUrl)
                .withResultsDestination(scaledNetworkDirPath)
                .build();
    }

    private String generateScaledNetworkDirPath(final Network network) {
        final String basePath = fileExporter.makeDestinationMinioPath(coreValidIntradayRequest.getTimestamp(), ARTIFACTS);
        final String variantName = network.getVariantManager().getWorkingVariantId();
        return String.format("%s/%s/%s-%s/", basePath, vertex.vertexId(), ++variantCounter, variantName);
    }
}
