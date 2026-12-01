/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.services;

import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.OpFab.I18nLabel;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.OpFab.OpFabCardJson;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.OpFab.OpFabSeverity;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.OpFab.OpFabState;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.TestUtils.createGlobalErrorOpFabCardJson;

class OpFabCardJsonTest {
    private static final String PUBLISHER = "GridCapa-valid";
    private static final String PROCESS = "CoreValid";
    private static final OpFabState STATE = OpFabState.GLOBAL_ERROR;
    private static final long DATE_EPOCH = 1798671600000L; // 31/12/2026 midnight
    private static final OpFabSeverity SEVERITY = OpFabSeverity.ALARM;
    private static final I18nLabel TITLE = new I18nLabel("Title",
                                                         Map.of("EN", "Title English", "FR", "Titre français"));
    private static final I18nLabel SUMMARY = new I18nLabel("Summary",
                                                           Map.of("EN", "Summary English", "FR", "Résumé français"));

    @Test
    void testOpFabCardJson() {
        final OpFabCardJson opFabCardJson = createGlobalErrorOpFabCardJson();
        Assertions.assertThat(opFabCardJson).isNotNull();
        Assertions.assertThat(opFabCardJson.getPublisher()).isEqualTo(PUBLISHER);
        Assertions.assertThat(opFabCardJson.getProcess()).isEqualTo(PROCESS);
        Assertions.assertThat(opFabCardJson.getProcessVersion()).isEqualTo("1");
        Assertions.assertThat(opFabCardJson.getProcessInstanceId()).isEqualTo("Id-test");
        Assertions.assertThat(opFabCardJson.getState()).isEqualTo(STATE);
        Assertions.assertThat(opFabCardJson.getStartDate()).isEqualTo(DATE_EPOCH);
        Assertions.assertThat(opFabCardJson.getSeverity()).isEqualTo(SEVERITY);
        Assertions.assertThat(opFabCardJson.getTitle()).isEqualTo(TITLE);
        Assertions.assertThat(opFabCardJson.getSummary()).isEqualTo(SUMMARY);
    }

}
