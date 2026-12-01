/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.services;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.configuration.OpFabProperties;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.OpFab.I18nLabel;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.OpFab.OpFabCardJson;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.OpFab.OpFabSeverity;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.OpFab.OpFabState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.List;


import static com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.OpFab.OpFabCardJson.dateToEpoch;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
public class OpFabEventServiceTest {

    @Autowired
    private OpFabEventService opFabEventService;
    @MockitoBean
    private OpFabProperties properties;
    @MockitoBean
    private RestClient restClient;
    @Mock
    private RestClient.RequestBodyUriSpec bodyUriSpec;
    @Mock
    private RestClient.RequestBodySpec bodySpec;
    @Mock
    private RestClient.ResponseSpec responseSpec;

    @BeforeEach
    void setup() {
        when(restClient.post()).thenReturn(bodyUriSpec);
        when(bodyUriSpec.uri(anyString())).thenReturn(bodySpec);
        when(bodySpec.contentType(any())).thenReturn(bodySpec);
        when(bodyUriSpec.uri(anyString())).thenReturn(bodySpec);
        when(bodySpec.contentType(any())).thenReturn(bodySpec);
        when(bodySpec.body(any())).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity()).thenReturn(ResponseEntity.ok().build());
    }

    @Test
    void shouldNotThrowException() {
        final I18nLabel title = I18nLabel.of("Global Application Error", null);
        final I18nLabel summary = I18nLabel.of("Core valid exception occurred", null);
        final String coreValidIntradayId = "Id-test";
        assertThatNoException().isThrownBy(() -> opFabEventService.sendGlobalError(coreValidIntradayId, title, summary));
    }

    @Test
    public void publishCardFailureTest() {
        final Logger logger = (Logger) LoggerFactory.getLogger(OpFabEventService.class);
        final ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        final I18nLabel title = I18nLabel.of("Global Application Error", null);
        final I18nLabel summary = I18nLabel.of("Core valid exception occurred", null);
        final String coreValidIntradayId = "Id-test";
        opFabEventService.sendGlobalError(coreValidIntradayId, title, summary);
        final List<ILoggingEvent> logs = appender.list;
        final ILoggingEvent logFirst = logs.getFirst();
        assertThat(logFirst.getLevel()).isEqualTo(Level.ERROR);
        assertThat(logFirst.getFormattedMessage()).contains("OpFab publish failed");
    }

    @Test
    public void publishCardGlobalErrorTest() {

        final ArgumentCaptor<OpFabCardJson> captor = ArgumentCaptor.forClass(OpFabCardJson.class);

        final String coreValidIntradayId = "Id-test";
        final I18nLabel title = I18nLabel.of("Global Application Error", null);
        final I18nLabel summary = I18nLabel.of("Core valid exception occurred", null);

        opFabEventService.sendGlobalError(coreValidIntradayId, title, summary);

        verify(restClient).post();
        verify(bodyUriSpec).uri(anyString());
        verify(bodySpec).contentType(any());
        verify(bodySpec).body(captor.capture());

        final OpFabCardJson cardPublished = captor.getValue();
        assertThat(cardPublished.getProcessInstanceId()).isEqualTo(coreValidIntradayId);
        assertThat(cardPublished.getState()).isEqualTo(OpFabState.GLOBAL_ERROR);
        assertThat(cardPublished.getStartDate()).isEqualTo(dateToEpoch(LocalDate.now()));
        assertThat(cardPublished.getSeverity()).isEqualTo(OpFabSeverity.ALARM);
        assertThat(cardPublished.getTitle().labelKey()).isEqualTo("Global Application Error");
        assertThat(cardPublished.getSummary().labelKey()).isEqualTo("Core valid exception occurred");
    }
}
