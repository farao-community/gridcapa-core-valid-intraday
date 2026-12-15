/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.utils;

import com.farao_community.farao.gridcapa_core_valid_commons.core_hub.CoreHub;
import com.farao_community.farao.gridcapa_core_valid_commons.vertex.Vertex;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.CnecRamBranchData;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.CoreValidIntradayTaskParameters;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.VertexToFrenchCnecs;
import org.jetbrains.annotations.NotNull;
import org.yaml.snakeyaml.util.Tuple;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;
import java.util.Optional;

import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.ComputeUtils.computeCnecVertexProduct;
import static java.math.RoundingMode.HALF_EVEN;
import static java.util.Comparator.comparing;
import static java.util.function.Predicate.not;

public final class FrenchDefiningCnecFinder {

    private FrenchDefiningCnecFinder() {
        // utility class
    }

    public static List<VertexToFrenchCnecs> getFrenchCnecsDefiningVertices(final List<Vertex> filteredVertices,
                                                                           final List<CnecRamBranchData> cnecs,
                                                                           final List<CoreHub> coreHubs,
                                                                           final CoreValidIntradayTaskParameters taskParameters) {

        return filteredVertices.stream().map(vertex -> vertexToFrenchCnecs(vertex, cnecs, coreHubs, taskParameters))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .limit(taskParameters.getMaxSelectedVertices())
                .toList();
    }

    private static Optional<VertexToFrenchCnecs> vertexToFrenchCnecs(final Vertex vertex,
                                                                     final List<CnecRamBranchData> cnecs,
                                                                     final List<CoreHub> coreHubs,
                                                                     final CoreValidIntradayTaskParameters taskParameters) {

        final List<CnecRamBranchData> marginFilteredCnecs = filterCnecsByMarginForVertex(vertex, cnecs, coreHubs, taskParameters.getRamMargin());
        final List<CnecRamBranchData> frenchNonLimitedCnecs = getFrenchNonLimitingCnecs(marginFilteredCnecs);
        final List<CnecRamBranchData> nonFrenchLimitingCnecs = getNonFrenchLimitingCnecs(marginFilteredCnecs);
        final List<CnecRamBranchData> frenchCorrespondingCnecs = nonFrenchLimitingCnecs.stream()
                .map(nonFrenchCnec -> getVertexCorrepondingFrenchCnec(nonFrenchCnec, frenchNonLimitedCnecs, coreHubs, taskParameters.getMergeAngle()))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();
        return frenchCorrespondingCnecs.isEmpty() ? Optional.empty() : Optional.of(new VertexToFrenchCnecs(vertex, frenchCorrespondingCnecs));
    }

    private static Optional<CnecRamBranchData> getVertexCorrepondingFrenchCnec(final CnecRamBranchData nonFrenchCnec,
                                                                               final List<CnecRamBranchData> frenchNonlimitedCnecs,
                                                                               final List<CoreHub> coreHubs,
                                                                               final int mergeAngle) {
        return frenchNonlimitedCnecs.stream().map(frCnec -> computeAngleBetweenCnecs(nonFrenchCnec, frCnec, coreHubs))
                .filter(t -> t._1().compareTo(BigDecimal.valueOf(mergeAngle)) < 0)
                .max(comparing(Tuple::_1))
                .map(Tuple::_2);

    }

    private static Tuple<BigDecimal, CnecRamBranchData> computeAngleBetweenCnecs(final CnecRamBranchData nonFrenchCnec,
                                                                                 final CnecRamBranchData frCnec,
                                                                                 final List<CoreHub> coreHubs) {
        final BigDecimal angle = coreHubs.stream()
                .filter(not(CoreHub::isHvdcHub))
                .map(CoreHub::clusterVerticeCode)
                .map(code -> getMultiplied(nonFrenchCnec, frCnec, code))
                .reduce(BigDecimal::add).orElseThrow(() -> new IllegalStateException(String.format("CNECs %S and %S are missing required coordinates for angle computation", frCnec.branchId(), nonFrenchCnec.branchId())));

        final BigDecimal frCnecNorm = computeNorm(nonFrenchCnec, coreHubs);
        final BigDecimal nonFrCnecNorm = computeNorm(frCnec, coreHubs);
        return new Tuple<>(angle.multiply(frCnecNorm).multiply(nonFrCnecNorm), frCnec);
    }

    private static @NotNull BigDecimal getMultiplied(final CnecRamBranchData nonFrenchCnec,
                                                   final CnecRamBranchData frCnec,
                                                   final String code) {
        return nonFrenchCnec.getPtdfValues().get(code).multiply(frCnec.getPtdfValues().get(code));
    }

    private static BigDecimal computeNorm(final CnecRamBranchData cnec,
                                          final List<CoreHub> coreHubs) {
        final BigDecimal norm = coreHubs.stream().map(CoreHub::clusterVerticeCode)
                .map(code -> cnec.getPtdfValues().get(code))
                .map(ptdfVal -> ptdfVal.multiply(ptdfVal))
                .reduce(BigDecimal::add).orElseThrow(() -> new IllegalStateException(String.format("Cannot compute norm of CNEC: %S", cnec.branchId())));
        return norm.sqrt(MathContext.DECIMAL32);
    }

    private static List<CnecRamBranchData> getNonFrenchLimitingCnecs(final List<CnecRamBranchData> marginFilteredCnecs) {
        return marginFilteredCnecs.stream().filter(not(CnecRamBranchData::isFrench).and(CnecRamBranchData::isPresolved)).toList();
    }

    private static List<CnecRamBranchData> getFrenchNonLimitingCnecs(final List<CnecRamBranchData> marginFilteredCnecs) {
        return marginFilteredCnecs.stream().filter(not(CnecRamBranchData::isPresolved).and(CnecRamBranchData::isFrench)).toList();
    }

    private static List<CnecRamBranchData> filterCnecsByMarginForVertex(final Vertex vertex,
                                                                        final List<CnecRamBranchData> cnecs,
                                                                        final List<CoreHub> coreHubs,
                                                                        final int marginRam) {
        return cnecs.stream().filter(cnec -> marginVertexCnec(vertex, cnec, coreHubs) < marginRam).toList();
    }

    // Computes distance (margin) between Cnec and Vertex
    private static int marginVertexCnec(final Vertex vertex,
                                        final CnecRamBranchData cnec,
                                        final List<CoreHub> coreHubs) {

        final BigDecimal cnecVerticeProduct = computeCnecVertexProduct(vertex, cnec, coreHubs);
        return cnec.ram() - cnecVerticeProduct.setScale(0, HALF_EVEN).intValue();
    }
}
