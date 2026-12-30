/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app;

import com.farao_community.farao.dichotomy.api.results.DichotomyResult;
import com.farao_community.farao.dichotomy.api.results.DichotomyStepResult;
import com.farao_community.farao.gridcapa_core_valid_commons.core_hub.CoreHub;
import com.farao_community.farao.gridcapa_core_valid_commons.core_hub.CoreHubsConfiguration;
import com.farao_community.farao.gridcapa_core_valid_commons.vertex.Vertex;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.exception.CoreValidIntradayInvalidDataException;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.resource.CoreValidIntradayFileResource;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.resource.CoreValidIntradayRequest;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.CnecRamBranchData;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.CoreValidIntradayTaskParameters;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.SelectedVertexData;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.ShiftStudyPointData;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.VertexToFrenchCnecs;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.entities.CiaParameter;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.services.CiaParameterService;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.services.FileExporter;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.services.FileImporter;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.services.PrefilterVertices;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.services.VerticesSelector;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.services.dichotomy.DichotomyParallelization;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.CnecRamMapper;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.IvaVolumesManager;
import com.farao_community.farao.rao_runner.api.resource.RaoSuccessResponse;
import com.farao_community.gridcapa_core_valid_intraday.xsd.f645.FlowBasedDomainDocument;
import com.powsybl.commons.report.ReportNode;
import com.powsybl.glsk.api.GlskDocument;
import com.powsybl.glsk.commons.ZonalData;
import com.powsybl.iidm.modification.scalable.Scalable;
import com.powsybl.iidm.network.Country;
import com.powsybl.iidm.network.Network;
import com.powsybl.openrao.commons.Unit;
import com.powsybl.openrao.data.crac.api.Crac;
import com.powsybl.openrao.data.crac.api.cnec.FlowCnec;
import com.powsybl.openrao.data.raoresult.api.RaoResult;
import com.powsybl.openrao.data.raoresult.api.extension.FlowResult;
import com.powsybl.openrao.data.refprog.referenceprogram.ReferenceProgram;
import com.powsybl.openrao.raoapi.parameters.RaoParameters;
import org.apache.commons.collections4.map.MultiKeyMap;
import org.slf4j.Logger;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.ComputeUtils.getGlobalNetPositionsByEICode;
import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.FrenchDefiningCnecFinder.getFrenchCnecsDefinedVertices;
import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.IvaVolumesManager.getOrderedIvasByCnec;

/**
 * @author Marc Schwitzguebel {@literal <marc.schwitzguebel_externe at rte-france.com>}
 */
@Component
public class CoreValidIntradayHandler {

    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd' 'HH:mm");

    private final FileImporter fileImporter;
    private final FileExporter fileExporter;
    private final PrefilterVertices prefilterVertices;
    private final VerticesSelector verticesSelector;
    private final DichotomyParallelization dichotomyParallelization;
    private final CoreHubsConfiguration coreHubsConfiguration;
    private final Logger businessLogger;
    private final CiaParameterService ciaParameterService;

    public CoreValidIntradayHandler(final FileImporter fileImporter,
                                    final FileExporter fileExporter,
                                    final Logger businessLogger,
                                    final PrefilterVertices prefilterVertices,
                                    final VerticesSelector verticesSelector,
                                    final DichotomyParallelization dichotomyParallelization,
                                    final CoreHubsConfiguration coreHubsConfiguration,
                                    final CiaParameterService ciaParameterService) {
        this.fileImporter = fileImporter;
        this.fileExporter = fileExporter;
        this.prefilterVertices = prefilterVertices;
        this.verticesSelector = verticesSelector;
        this.dichotomyParallelization = dichotomyParallelization;
        this.coreHubsConfiguration = coreHubsConfiguration;
        this.businessLogger = businessLogger;
        this.ciaParameterService = ciaParameterService;
    }

    public String handleCoreValidIntradayRequest(final CoreValidIntradayRequest coreValidIntradayRequest) {
        setUpEventLogging(coreValidIntradayRequest);
        final OffsetDateTime targetProcessDateTime = coreValidIntradayRequest.getTimestamp();
        final String formattedTimestamp = TIMESTAMP_FORMATTER.format(targetProcessDateTime);
        final CoreValidIntradayTaskParameters coreValidIntradayTaskParameters = new CoreValidIntradayTaskParameters(coreValidIntradayRequest.getTaskParameterList());
        businessLogger.info("Starting computation of request id: {}, for timestamp: {}, task parameters are: {}",
                            coreValidIntradayRequest.getId(), formattedTimestamp, coreValidIntradayTaskParameters.toJsonString());
        // imports
        final FlowBasedDomainDocument flowBasedDomainCnecRam = fileImporter.importCnecRamFile(coreValidIntradayRequest.getCnecRam());
        final List<Vertex> importedVertices = fileImporter.importVertices(coreValidIntradayRequest.getVertices());
        final Network network = fileImporter.importNetwork(coreValidIntradayRequest.getCgm());
        final GlskDocument glskDocument = fileImporter.importGlskFile(coreValidIntradayRequest.getGlsk());
        final CoreValidIntradayFileResource cracFile = getCracOrMergedCnecFile(coreValidIntradayRequest);
        final Crac filteredCrac = filterFrenchCnecs(fileImporter.importMergedCnec(cracFile, network, targetProcessDateTime).getCrac());
        final ReferenceProgram marketPoints = fileImporter.importReferenceProgram(coreValidIntradayRequest.getMarketPoint(), targetProcessDateTime);
        // select vertices
        final List<CnecRamBranchData> cnecRamBranchData = CnecRamMapper.mapCnecRamToBranches(flowBasedDomainCnecRam);
        final List<CoreHub> coreHubs = coreHubsConfiguration.getCoreHubs();
        final Map<String, Double> globalNetPositions = getGlobalNetPositionsByEICode(marketPoints, coreHubs);
        final List<Vertex> prefilteredVertices = prefilterVertices.prefilterVertices(targetProcessDateTime, globalNetPositions, network, importedVertices, coreValidIntradayTaskParameters);
        businessLogger.info("Prefiltered vertices count: {}", prefilteredVertices.size());
        final List<SelectedVertexData> ponderatedSelection = verticesSelector.selectionSynthesis(prefilteredVertices, globalNetPositions, cnecRamBranchData, coreValidIntradayTaskParameters);
        final String logVerticesPonderated = logVertices(ponderatedSelection);
        businessLogger.info("Selected vertices are : {}", logVerticesPonderated);
        // shift and dichotomy
        final ShiftStudyPointData shiftStudyPointData = fillStudyPointData(coreValidIntradayRequest.getTimestamp(),
                                                                           globalNetPositions,
                                                                           glskDocument,
                                                                           network,
                                                                           filteredCrac);
        // save network to be able to have different copies per vertex
        fileExporter.saveNetworkForTimestamp(network, coreValidIntradayRequest.getTimestamp());
        // run parallel dichotomy on every chosen vertex
        final List<Vertex> selectedVertices = getVerticesFromSelectedVertexData(ponderatedSelection);
        // limit to vertices with defining french CNECs
        final List<VertexToFrenchCnecs> vertexToFrenchCnecs = getFrenchCnecsDefinedVertices(selectedVertices, cnecRamBranchData, coreHubs, coreValidIntradayTaskParameters, businessLogger);
        final List<Vertex> frenchCnecDefinedVertices = vertexToFrenchCnecs.stream().map(VertexToFrenchCnecs::vertex).toList();
        final List<CnecRamBranchData> frenchCnecs = cnecRamBranchData.stream().filter(CnecRamBranchData::isFrench).toList();
        final BigDecimal chargeRateLimit = ciaParameterService.getParameterFromDataBase()
                .map(CiaParameter::getNetworkConstraintLevel)
                .orElseThrow(() -> new CoreValidIntradayInvalidDataException("No CIA parameters found"))
                .getChargeRateLimit();
        final Map<Vertex, DichotomyResult<RaoSuccessResponse>> raoResultByVertex = dichotomyParallelization.launchDichotomy(
                frenchCnecs,
                chargeRateLimit,
                frenchCnecDefinedVertices,
                coreValidIntradayRequest,
                shiftStudyPointData
        );
        // log limiting elements
        raoResultByVertex.forEach((vertex, dichotomyResult) -> logLimitingElement(vertex, dichotomyResult, filteredCrac));
        // compute IVAs
        final IvaVolumesManager ivaVolumesManager = new IvaVolumesManager(raoResultByVertex, vertexToFrenchCnecs, coreHubsConfiguration, businessLogger);
        final MultiKeyMap<String, BigDecimal> totalIvas = ivaVolumesManager.computeTotalIvas();
        // output IVAs
        fileExporter.saveIvaForTimestamp(getOrderedIvasByCnec(totalIvas, targetProcessDateTime));
        return coreValidIntradayRequest.getId();
    }

    private CoreValidIntradayFileResource getCracOrMergedCnecFile(final CoreValidIntradayRequest coreValidIntradayRequest) {
        // CIA CRAC is optionnal, fallback is merged CNEC
        final CoreValidIntradayFileResource ciaCrac = coreValidIntradayRequest.getCiaCrac();
        if (ciaCrac != null) {
            return ciaCrac;
        } else {
            businessLogger.info("F617 CIA CRAC file absent, falling back on F666 merged CNEC file");
            return coreValidIntradayRequest.getMergedCnec();
        }
    }

    private void logLimitingElement(final Vertex vertex,
                                    final DichotomyResult<RaoSuccessResponse> dichotomyResult,
                                    final Crac filteredCrac) {
        if (hasRaoResult(dichotomyResult.getLowestInvalidStep())) {
            final RaoResult raoResult = dichotomyResult.getLowestInvalidStep().getRaoResult();
            final String limitingElement = getLimitingElement(filteredCrac, raoResult);
            businessLogger.info("Limiting elements for vertex {}: {}", vertex.vertexId(), limitingElement);
        }
    }

    private static void setUpEventLogging(final CoreValidIntradayRequest coreValidIntradayRequest) {
        MDC.put("gridcapa-task-id", coreValidIntradayRequest.getId());
    }

    private String logVertices(final List<SelectedVertexData> selectedVertexData) {
        return selectedVertexData.stream()
                .map(SelectedVertexData::toString).collect(Collectors.joining(", "));
    }

    private List<Vertex> getVerticesFromSelectedVertexData(final List<SelectedVertexData> selectedVertexData) {
        return selectedVertexData.stream()
                .map(SelectedVertexData::getVertex)
                .toList();
    }

    private ShiftStudyPointData fillStudyPointData(final OffsetDateTime timestamp,
                                                   final Map<String, Double> globalNetPositions,
                                                   final GlskDocument glskDocument,
                                                   final Network network,
                                                   final Crac crac) {
        final ZonalData<Scalable> scalableZonalData = glskDocument.getZonalScalable(network, timestamp.toInstant());
        final String jsonCracUrl = fileExporter.saveCracInJsonFormat(crac, timestamp);
        final RaoParameters raoParameters = RaoParameters.load(ReportNode.NO_OP);
        final String raoParametersUrl = fileExporter.saveRaoParametersAndGetUrl(raoParameters);
        return new ShiftStudyPointData(globalNetPositions, scalableZonalData, crac, jsonCracUrl, raoParametersUrl);
    }

    private static String getLimitingElement(final Crac crac,
                                             final RaoResult raoResult) {
        Optional<FlowCnec> worstCnec = crac.getFlowCnecs().stream().min(Comparator.comparing(fc -> computeFlowMargin(raoResult, fc)));
        return worstCnec.map(c -> c.getName() + ", margin: " + computeFlowMargin(raoResult, c)).orElse("None");
    }

    private static double computeFlowMargin(final RaoResult raoResult,
                                            final FlowCnec flowCnec) {

        FlowResult flowResult = raoResult.getExtension(FlowResult.class);
        return flowResult.getMargin(flowCnec.getState().getInstant(), flowCnec, Unit.MEGAWATT);
    }

    private static boolean hasRaoResult(final DichotomyStepResult<?> stepResult) {
        return stepResult != null && stepResult.getRaoResult() != null;
    }

    private Crac filterFrenchCnecs(final Crac crac) {
        final Set<String> nonFrCnecIds = crac.getFlowCnecs().stream()
                .filter(cnec -> !cnec.getOperator().equals(Country.FR.name()))
                .map(FlowCnec::getId)
                .collect(Collectors.toUnmodifiableSet());
        crac.removeFlowCnecs(nonFrCnecIds);
        return crac;
    }
}
