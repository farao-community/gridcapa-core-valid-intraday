/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.services;

import com.farao_community.farao.gridcapa_core_valid_intraday.app.configuration.OpFabProperties;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.OpFab.I18nLabel;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.OpFab.OpFabCardJson;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.OpFab.OpFabSeverity;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.OpFab.OpFabState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;

@Service
public class OpFabEventService {

    private static final Logger LOGGER = LoggerFactory.getLogger(OpFabEventService.class);
    private final RestClient restClient;
    private final OpFabProperties opFabProperties;
    private final Logger businessLogger;

    public OpFabEventService(final RestClient restClient,
                             final OpFabProperties opFabProperties,
                             final Logger businessLogger) {
        this.restClient = restClient;
        this.opFabProperties = opFabProperties;
        this.businessLogger = businessLogger;

    }

    public void sendGlobalError(final String processId,
                                final I18nLabel title,
                                final I18nLabel summary) {
        publishCardJson(new OpFabCardJson(
                "1",
                processId,
                OpFabState.GLOBAL_ERROR,
                LocalDate.now(),
                OpFabSeverity.ALARM,
                title,
                summary
        ));
    }

    private void publishCardJson(final OpFabCardJson card) {
        try {
            restClient.post()
                    .uri(opFabProperties.getUrl() + "/cards-publication/cards")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(card)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            LOGGER.error("OpFab publish failed: {}", e.getMessage());
            businessLogger.error("OpFab publish failed: {}", e.getMessage());
        }
    }
}
