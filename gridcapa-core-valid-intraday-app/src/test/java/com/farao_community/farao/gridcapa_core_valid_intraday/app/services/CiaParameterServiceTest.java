/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.services;

import com.farao_community.farao.gridcapa_core_valid_intraday.app.dtos.CiaParameterDto;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.entities.CiaParameter;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.entities.NetworkConstraintLevel;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.repositories.CiaParameterRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
class CiaParameterServiceTest {

    @MockitoBean
    CiaParameterRepository ciaParameterRepository;

    @Autowired
    CiaParameterService ciaParameterService;

    @Test
    void getParametersNoneTest() {
        when(ciaParameterRepository.findAll()).thenReturn(List.of());
        final Optional<CiaParameterDto> parameters = ciaParameterService.getParameters();
        assertThat(parameters).isNotPresent();
    }

    @Test
    void getParametersTest() {
        final int minRam = 22;
        final int rdCt = 5000;
        final NetworkConstraintLevel four = NetworkConstraintLevel.FOUR;
        final CiaParameter ciaParameter = new CiaParameter();
        ciaParameter.setMinRam(minRam);
        ciaParameter.setNetworkConstraintLevel(four);
        ciaParameter.setRedispatchCounterTrading(rdCt);

        when(ciaParameterRepository.findAll()).thenReturn(List.of(ciaParameter));
        final Optional<CiaParameterDto> parameters = ciaParameterService.getParameters();
        assertThat(parameters).isPresent();
        final CiaParameterDto actual = parameters.get();
        assertThat(actual.getMinRam()).isEqualTo(minRam);
        assertThat(actual.getRedispatchCounterTrading()).isEqualTo(rdCt);
        assertThat(actual.getNetworkConstraintLevel()).isEqualTo(four);
    }

    @Test
    void upsertParameters() {
        final int constraintLevel = 2;
        final int rdCt = 4000;
        final int minRam = 20;
        final OffsetDateTime now = OffsetDateTime.now();
        final CiaParameterDto ciaParameterDto = new CiaParameterDto(now, constraintLevel, rdCt, minRam);
        final CiaParameter ciaParameter = new CiaParameter();
        ciaParameter.setTimestamp(ciaParameterDto.getTimestamp());
        ciaParameter.setNetworkConstraintLevel(ciaParameterDto.getNetworkConstraintLevel());
        ciaParameter.setRedispatchCounterTrading(ciaParameterDto.getRedispatchCounterTrading());
        ciaParameter.setMinRam(ciaParameterDto.getMinRam());
        when(ciaParameterRepository.findAll()).thenReturn(List.of());
        when(ciaParameterRepository.saveAndFlush(any())).thenReturn(ciaParameter);
        final CiaParameterDto parameter = ciaParameterService.upsertParameters(ciaParameterDto);
        assertThat(parameter.getTimestamp()).isEqualTo(ciaParameterDto.getTimestamp());
        assertThat(parameter.getMinRam()).isEqualTo(ciaParameterDto.getMinRam());
        assertThat(parameter.getRedispatchCounterTrading()).isEqualTo(ciaParameterDto.getRedispatchCounterTrading());
        assertThat(parameter.getNetworkConstraintLevel()).isEqualTo(ciaParameterDto.getNetworkConstraintLevel());

    }
}
