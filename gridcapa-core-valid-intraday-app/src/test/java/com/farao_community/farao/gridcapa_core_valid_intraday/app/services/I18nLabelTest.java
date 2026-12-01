/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.services;

import com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.OpFab.I18nLabel;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Map;

class I18nLabelTest {
    private static final String KEY = "Title Test";
    private static final Map<String, String> NULL_PARAMETERS = null;
    private static final Map<String, String> PARAMETERS = Map.of("EN", "English parameter", "FR", "Paramètre français");

    @Test
    void testI18nLabel() {
        final String key = "Title Test";
        final Map<String, String> parameters = null;
        final I18nLabel i18nLabel = new I18nLabel(key, parameters);
        Assertions.assertThat(i18nLabel).isNotNull();
        Assertions.assertThat(i18nLabel.labelKey()).isEqualTo(KEY);
        Assertions.assertThat(i18nLabel.labelParameters()).isEqualTo(NULL_PARAMETERS);
    }

    @Test
    void testI18nLabelParameters() {
        final String key = "Title Test";
        final Map<String, String> parameters = Map.of("EN", "English parameter", "FR", "Paramètre français");
        final I18nLabel i18nLabel = new I18nLabel(key, parameters);
        Assertions.assertThat(i18nLabel).isNotNull();
        Assertions.assertThat(i18nLabel.labelKey()).isEqualTo(KEY);
        Assertions.assertThat(i18nLabel.labelParameters()).isEqualTo(PARAMETERS);
    }
}
