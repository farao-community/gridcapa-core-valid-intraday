/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.dtos;

import com.farao_community.farao.gridcapa_core_valid_intraday.api.exception.CoreValidIntradayInvalidDataException;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.entities.NetworkConstraintLevel;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class CiaParameterDtoTest {

    @Test
    void testConstructor() {
        final OffsetDateTime dateTime = OffsetDateTime.now();
        final int constraintLevel = 5;
        final int rdCt = 450;
        final int minRam = 20;

        CiaParameterDto ciaParameterDto = new CiaParameterDto(dateTime, constraintLevel, rdCt, minRam);

        assertThat(ciaParameterDto).isNotNull();
        assertThat(ciaParameterDto.getTimestamp()).isEqualTo(dateTime);
        assertThat(ciaParameterDto.getNetworkConstraintLevel()).isEqualTo(NetworkConstraintLevel.FIVE);
        assertThat(ciaParameterDto.getRedispatchCounterTrading()).isEqualTo(rdCt);
        assertThat(ciaParameterDto.getMinRam()).isEqualTo(minRam);
    }

    @Test
    void testAccessors() {
        final OffsetDateTime dateTime = OffsetDateTime.now();
        final int rdCt = 500;
        final int minRam = 30;
        final int zero = 0;
        CiaParameterDto ciaParameterDto = new CiaParameterDto(dateTime, 1, zero, zero);

        assertThat(ciaParameterDto).isNotNull();
        assertThat(ciaParameterDto.getTimestamp()).isEqualTo(dateTime);
        assertThat(ciaParameterDto.getNetworkConstraintLevel()).isEqualTo(NetworkConstraintLevel.ONE);
        assertThat(ciaParameterDto.getRedispatchCounterTrading()).isEqualTo(zero);
        assertThat(ciaParameterDto.getMinRam()).isEqualTo(zero);
        //setters
        final OffsetDateTime dateTime2 = OffsetDateTime.now();
        final NetworkConstraintLevel ncl = NetworkConstraintLevel.EIGHT;
        ciaParameterDto.setTimestamp(dateTime2);
        ciaParameterDto.setNetworkConstraintLevel(ncl);
        ciaParameterDto.setRedispatchCounterTrading(rdCt);
        ciaParameterDto.setMinRam(minRam);

        assertThat(ciaParameterDto.getTimestamp()).isEqualTo(dateTime2);
        assertThat(ciaParameterDto.getNetworkConstraintLevel()).isEqualTo(ncl);
        assertThat(ciaParameterDto.getRedispatchCounterTrading()).isEqualTo(rdCt);
        assertThat(ciaParameterDto.getMinRam()).isEqualTo(minRam);

    }

    @Test
    void testConstructorThrows() {
        final OffsetDateTime dateTime = OffsetDateTime.now();
        final int zero = 0;
        Assertions.assertThatExceptionOfType(CoreValidIntradayInvalidDataException.class).isThrownBy(() -> new CiaParameterDto(dateTime, zero, zero, zero)).withMessage("Value {0} is not a network constraint level value (1-10)");
    }

}
