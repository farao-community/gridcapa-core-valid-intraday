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
import org.slf4j.Logger;
import org.yaml.snakeyaml.util.Tuple;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.ComputeUtils.computeCnecVertexProduct;
import static java.math.RoundingMode.HALF_EVEN;
import static java.util.Comparator.comparing;
import static java.util.function.Predicate.not;

public final class FrenchDefiningCnecFinder {

    private FrenchDefiningCnecFinder() {
        // utility class
    }

    public static List<VertexToFrenchCnecs> getFrenchCnecsDefinedVertices(final List<Vertex> filteredVertices,
                                                                          final List<CnecRamBranchData> cnecs,
                                                                          final List<CoreHub> coreHubs,
                                                                          final CoreValidIntradayTaskParameters taskParameters,
                                                                          final Logger businessLogger) {

        return filteredVertices.stream().map(vertex -> vertexToFrenchCnecs(vertex, cnecs, coreHubs, taskParameters, businessLogger))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .limit(taskParameters.getMaxSelectedVertices())
                .toList();
    }

    private static Optional<VertexToFrenchCnecs> vertexToFrenchCnecs(final Vertex vertex,
                                                                     final List<CnecRamBranchData> cnecs,
                                                                     final List<CoreHub> coreHubs,
                                                                     final CoreValidIntradayTaskParameters taskParameters,
                                                                     final Logger businessLogger) {

        final List<CoreHub> coreHubsWithoutHvdcs = coreHubs.stream().filter(not(CoreHub::isHvdcHub)).toList();
        final List<CnecRamBranchData> marginFilteredCnecs = filterCnecsByMarginForVertex(vertex, cnecs, coreHubsWithoutHvdcs, taskParameters.getRamMargin());
        final List<CnecRamBranchData> frenchNonLimitedCnecs = getFrenchCnecs(marginFilteredCnecs);
        final List<CnecRamBranchData> nonFrenchLimitingCnecs = getNonFrenchLimitingCnecs(marginFilteredCnecs);
        final List<CnecRamBranchData> frenchCorrespondingCnecs = nonFrenchLimitingCnecs.stream()
                .map(nonFrenchCnec -> getVertexCorrespondingFrenchCnec(nonFrenchCnec, frenchNonLimitedCnecs, coreHubsWithoutHvdcs, taskParameters.getMergeAngle(), businessLogger))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();
        return frenchCorrespondingCnecs.isEmpty() ? Optional.empty() : Optional.of(new VertexToFrenchCnecs(vertex, frenchCorrespondingCnecs));
    }

    private static Optional<CnecRamBranchData> getVertexCorrespondingFrenchCnec(final CnecRamBranchData nonFrenchCnec,
                                                                                final List<CnecRamBranchData> frenchNonlimitedCnecs,
                                                                                final List<CoreHub> coreHubs,
                                                                                final double mergeAngle,
                                                                                final Logger businessLogger) {
        return frenchNonlimitedCnecs.stream().map(frCnec -> computeAngleCosineBetweenCnecs(nonFrenchCnec, frCnec, coreHubs, businessLogger))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .filter(t -> isAngleGreaterThan(mergeAngle, t))
                .max(comparing(Tuple::_1))
                .map(Tuple::_2);

    }

    private static boolean isAngleGreaterThan(final double mergeAngle,
                                              final Tuple<BigDecimal, CnecRamBranchData> t) {
        return t._1().compareTo(BigDecimal.valueOf(mergeAngle)) >= 0;
    }

    private static Optional<Tuple<BigDecimal, CnecRamBranchData>> computeAngleCosineBetweenCnecs(final CnecRamBranchData nonFrenchCnec,
                                                                                                 final CnecRamBranchData frCnec,
                                                                                                 final List<CoreHub> coreHubs,
                                                                                                 final Logger businessLogger) {
        final BigDecimal angle = coreHubs.stream()
                .map(CoreHub::clusterVerticeCode)
                .map(code -> computeScalarProduct(nonFrenchCnec, frCnec, code))
                .reduce(BigDecimal::add).orElseThrow(() -> new IllegalStateException(String.format("CNECs %S and %S are missing required coordinates for angle computation", frCnec.branchId(), nonFrenchCnec.branchId())));

        final BigDecimal frCnecNorm = computeNorm(nonFrenchCnec, coreHubs);
        final BigDecimal nonFrCnecNorm = computeNorm(frCnec, coreHubs);
        if (isZero(frCnecNorm) || isZero(nonFrCnecNorm)) {
            return Optional.empty();
        }
        final BigDecimal cosine = angle.divide(frCnecNorm, HALF_EVEN).divide(nonFrCnecNorm, HALF_EVEN);
        businessLogger.info("[COSINE ANGLE] non french CNEC id: {}, french CNEC id: {}, cos value: {}", nonFrenchCnec.branchId(), frCnec.branchId(), cosine);
        return Optional.of(new Tuple<>(cosine, frCnec));
    }

    private static boolean isZero(BigDecimal norm) {
        return BigDecimal.ZERO.compareTo(norm) == 0;
    }

    private static @NotNull BigDecimal computeScalarProduct(final CnecRamBranchData nonFrenchCnec,
                                                            final CnecRamBranchData frCnec,
                                                            final String code) {
        return nonFrenchCnec.getPtdfValue(code).multiply(frCnec.getPtdfValue(code));
    }

    private static BigDecimal computeNorm(final CnecRamBranchData cnec,
                                          final List<CoreHub> coreHubs) {
        final BigDecimal norm = coreHubs.stream()
                .map(CoreHub::clusterVerticeCode)
                .map(cnec::getPtdfValue)
                .map(ptdfVal -> ptdfVal.multiply(ptdfVal))
                .reduce(BigDecimal::add).orElseThrow(() -> new IllegalStateException(String.format("Cannot compute norm of CNEC: %S", cnec.branchId())));
        return norm.sqrt(MathContext.DECIMAL128);
    }

    private static List<CnecRamBranchData> getNonFrenchLimitingCnecs(final List<CnecRamBranchData> marginFilteredCnecs) {
        return marginFilteredCnecs.stream().filter(not(CnecRamBranchData::isFrench).and(CnecRamBranchData::isPresolved)).toList();
    }

    private static List<CnecRamBranchData> getFrenchCnecs(final List<CnecRamBranchData> marginFilteredCnecs) {
        return marginFilteredCnecs.stream().filter(CnecRamBranchData::isFrench).toList();
    }

    private static List<CnecRamBranchData> filterCnecsByMarginForVertex(final Vertex vertex,
                                                                        final List<CnecRamBranchData> cnecs,
                                                                        final List<CoreHub> coreHubs,
                                                                        final int marginRam) {
        return cnecs.stream().filter(isWithinMarginDistanceFromVertex(vertex, coreHubs, marginRam)).toList();
    }

    // Computes distance (margin) between Cnec and Vertex
    private static Predicate<CnecRamBranchData> isWithinMarginDistanceFromVertex(final Vertex vertex,
                                                                                 final List<CoreHub> coreHubs,
                                                                                 final int marginRam) {
        return c -> BigDecimal.valueOf(c.ram()).subtract(computeCnecVertexProduct(vertex, c, coreHubs)).setScale(0, HALF_EVEN).intValue() < marginRam;
    }
}
