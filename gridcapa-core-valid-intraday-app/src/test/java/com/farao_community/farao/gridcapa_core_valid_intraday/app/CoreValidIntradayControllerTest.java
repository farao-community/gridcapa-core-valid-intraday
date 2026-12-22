/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app;

import com.farao_community.farao.gridcapa_core_valid_intraday.api.exception.CoreValidIntradayInvalidDataException;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.dtos.CiaParameterDto;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.entities.NetworkConstraintLevel;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.services.CiaParameterService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;


@SpringBootTest
class CoreValidIntradayControllerTest {


    @Autowired
    private CoreValidIntradayController coreValidIntradayController;

    @MockitoBean
    private CiaParameterService ciaParameterService;

    @Test
    void testGetCiaParametersNoContent() {
        when(ciaParameterService.getParameters()).thenReturn(Optional.empty());
        final ResponseEntity<CiaParameterDto> ciaParameters = coreValidIntradayController.getCiaParameters();
        assertThat(ciaParameters.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    void testGetCiaParameters() {
        final int rdCt = 2;
        final OffsetDateTime now = OffsetDateTime.now();
        final int minRam = 3;
        when(ciaParameterService.getParameters()).thenReturn(Optional.of(new CiaParameterDto(now, 1, rdCt, minRam)));
        final ResponseEntity<CiaParameterDto> ciaParameters = coreValidIntradayController.getCiaParameters();
        assertThat(ciaParameters.getStatusCode()).isEqualTo(HttpStatus.OK);
        final CiaParameterDto body = ciaParameters.getBody();
        assertThat(body).isNotNull();
        assertThat(body.getTimestamp()).isEqualTo(now);
        assertThat(body.getNetworkConstraintLevel()).isEqualTo(NetworkConstraintLevel.ONE);
        assertThat(body.getRedispatchCounterTrading()).isEqualTo(rdCt);
        assertThat(body.getMinRam()).isEqualTo(minRam);
    }

    @Test
    void testUpsertCiaParametersCreated() {
        final int rdCt = 2;
        final OffsetDateTime now = OffsetDateTime.now();
        final int minRam = 3;
        final CiaParameterDto ciaParameterDto = new CiaParameterDto(now, 1, rdCt, minRam);
        when(ciaParameterService.getParameters()).thenReturn(Optional.empty());
        when(ciaParameterService.upsertParameters(any())).thenReturn(ciaParameterDto);
        final ResponseEntity<CiaParameterDto> ciaParameters = coreValidIntradayController.upsertCiaParameters(ciaParameterDto);
        assertThat(ciaParameters.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        final CiaParameterDto body = ciaParameters.getBody();
        assertThat(body).isNotNull();
        assertThat(body.getTimestamp()).isEqualTo(now);
        assertThat(body.getNetworkConstraintLevel()).isEqualTo(NetworkConstraintLevel.ONE);
        assertThat(body.getRedispatchCounterTrading()).isEqualTo(rdCt);
        assertThat(body.getMinRam()).isEqualTo(minRam);
    }

    @Test
    void testUpsertCiaParametersOk() {
        final int rdCt = 2;
        final OffsetDateTime now = OffsetDateTime.now();
        final int minRam = 3;
        final CiaParameterDto ciaParameterDto = new CiaParameterDto(now, 1, rdCt, minRam);
        when(ciaParameterService.getParameters()).thenReturn(Optional.of(ciaParameterDto));
        when(ciaParameterService.upsertParameters(any())).thenReturn(ciaParameterDto);
        final ResponseEntity<CiaParameterDto> ciaParameters = coreValidIntradayController.upsertCiaParameters(ciaParameterDto);
        assertThat(ciaParameters.getStatusCode()).isEqualTo(HttpStatus.OK);
        final CiaParameterDto body = ciaParameters.getBody();
        assertThat(body).isNotNull();
        assertThat(body.getTimestamp()).isEqualTo(now);
        assertThat(body.getNetworkConstraintLevel()).isEqualTo(NetworkConstraintLevel.ONE);
        assertThat(body.getRedispatchCounterTrading()).isEqualTo(rdCt);
        assertThat(body.getMinRam()).isEqualTo(minRam);
    }


    @Test
    void testUpsertCiaParametersKo() {
        final int rdCt = 2;
        final OffsetDateTime now = OffsetDateTime.now();
        final int minRam = 3;
        final CiaParameterDto ciaParameterDto = new CiaParameterDto(now, 1, rdCt, minRam);
        when(ciaParameterService.getParameters()).thenReturn(Optional.of(ciaParameterDto));
        when(ciaParameterService.upsertParameters(any())).thenThrow(new CoreValidIntradayInvalidDataException("test"));
        final ResponseEntity<CiaParameterDto> ciaParameters = coreValidIntradayController.upsertCiaParameters(ciaParameterDto);
        assertThat(ciaParameters.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        final CiaParameterDto body = ciaParameters.getBody();
        assertThat(body).isNotNull();
        assertThat(body.getTimestamp()).isEqualTo(now);
        assertThat(body.getNetworkConstraintLevel()).isEqualTo(NetworkConstraintLevel.ONE);
        assertThat(body.getRedispatchCounterTrading()).isEqualTo(rdCt);
        assertThat(body.getMinRam()).isEqualTo(minRam);
    }
}
