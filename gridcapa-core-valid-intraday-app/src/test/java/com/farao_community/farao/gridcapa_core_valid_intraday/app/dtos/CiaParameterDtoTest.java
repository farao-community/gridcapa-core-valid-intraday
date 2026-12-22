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
        assertThat(ciaParameterDto.getStartDate()).isEqualTo(dateTime);
        assertThat(ciaParameterDto.getConstraintLevel()).isEqualTo(NetworkConstraintLevel.FIVE);
        assertThat(ciaParameterDto.getRdCt()).isEqualTo(rdCt);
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
        assertThat(ciaParameterDto.getStartDate()).isEqualTo(dateTime);
        assertThat(ciaParameterDto.getConstraintLevel()).isEqualTo(NetworkConstraintLevel.ONE);
        assertThat(ciaParameterDto.getRdCt()).isEqualTo(zero);
        assertThat(ciaParameterDto.getMinRam()).isEqualTo(zero);
        //setters
        final OffsetDateTime dateTime2 = OffsetDateTime.now();
        final NetworkConstraintLevel ncl = NetworkConstraintLevel.EIGHT;
        ciaParameterDto.setStartDate(dateTime2);
        ciaParameterDto.setConstraintLevel(ncl);
        ciaParameterDto.setRdCt(rdCt);
        ciaParameterDto.setMinRam(minRam);

        assertThat(ciaParameterDto.getStartDate()).isEqualTo(dateTime2);
        assertThat(ciaParameterDto.getConstraintLevel()).isEqualTo(ncl);
        assertThat(ciaParameterDto.getRdCt()).isEqualTo(rdCt);
        assertThat(ciaParameterDto.getMinRam()).isEqualTo(minRam);

    }

    @Test
    void testConstructorThrowsWhenInvalidData() {
        final OffsetDateTime dateTime = OffsetDateTime.now();
        final int zero = 0;
        Assertions.assertThatExceptionOfType(CoreValidIntradayInvalidDataException.class).isThrownBy(() -> new CiaParameterDto(dateTime, zero, zero, zero)).withMessage("Value {0} is not a network constraint level value (1-10)");
    }

}
