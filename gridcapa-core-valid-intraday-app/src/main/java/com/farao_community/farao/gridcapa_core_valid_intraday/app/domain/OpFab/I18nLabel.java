/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.OpFab;

import java.util.Map;

public record I18nLabel(String labelKey, Map<String, String> labelParameters) {
    public static I18nLabel of(String labelKey) {
        return new I18nLabel(labelKey, Map.of());
    }

    public static I18nLabel of(
            String labelKey,
            Map<String, String> labelParameters) {
        return new I18nLabel(labelKey, labelParameters);
    }
}
