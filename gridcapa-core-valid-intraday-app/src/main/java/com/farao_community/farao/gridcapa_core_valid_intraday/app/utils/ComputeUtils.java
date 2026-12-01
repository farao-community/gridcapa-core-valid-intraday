/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.utils;

import com.farao_community.farao.gridcapa_core_valid_commons.core_hub.CoreHub;
import com.farao_community.farao.gridcapa_core_valid_commons.vertex.Vertex;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.exception.CoreValidIntradayInvalidDataException;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.CnecRamBranchData;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.HvdcToEiCode;
import com.powsybl.iidm.network.Country;
import com.powsybl.openrao.commons.EICode;
import com.powsybl.openrao.data.refprog.referenceprogram.ReferenceProgram;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public final class ComputeUtils {

    private ComputeUtils() {
        // utility class
    }

    public static EICode getEICodeFromHub(final CoreHub hub) {
        if (hub.isHvdcHub()) {
            return HvdcToEiCode.valueOf(hub.clusterVerticeCode()).getEICode();
        } else {
            return new EICode(hub.country());
        }
    }

    public static EICode getEICodeFromClusterVerticeCode(final String clusterVerticeCode) {
        //if hvdc clusterVerticeCode is i.e. DE_AL or BE_AL
        if (clusterVerticeCode.length() > 2) {
            return HvdcToEiCode.valueOf(clusterVerticeCode).getEICode();
        } else {
            // if not hvdc clusterVerticeCode == country code
            return new EICode(Country.valueOf(clusterVerticeCode));
        }
    }

    public static BigDecimal computeCnecVertexProduct(final Vertex vertex,
                                                      final CnecRamBranchData cnec,
                                                      final List<CoreHub> coreHubs) {
        return coreHubs.stream()
                .map(CoreHub::clusterVerticeCode)
                .map(code -> multiplyVertexAndCnecCoordinates(vertex, cnec, code))
                .reduce(BigDecimal::add)
                .orElseThrow(() -> new IllegalStateException(
                        String.format("Vertex %d and Cnec %S missing required coordinates for product computation",
                                      vertex.vertexId(), cnec.branchId())
                ));
    }

    private static BigDecimal multiplyVertexAndCnecCoordinates(final Vertex vertex,
                                                               final CnecRamBranchData cnec,
                                                               final String code) {
        return cnec.getPtdfValues().get(code).multiply(BigDecimal.valueOf(vertex.coordinates().get(code)));
    }

    public static Supplier<CoreValidIntradayInvalidDataException> dataErrorWithMessage(final String message,
                                                                                       final Object... args) {
        return () -> new CoreValidIntradayInvalidDataException(message.formatted(args));
    }

    public static Map<String, Double> getGlobalNetPositionsByEICode(final ReferenceProgram referenceProgram,
                                                                    final List<CoreHub> coreHubs) {
        return coreHubs.stream()
                .map(ComputeUtils::getEICodeFromHub)
                .collect(Collectors.toMap(
                        EICode::getAreaCode,
                        referenceProgram::getGlobalNetPosition
                ));
    }
}
