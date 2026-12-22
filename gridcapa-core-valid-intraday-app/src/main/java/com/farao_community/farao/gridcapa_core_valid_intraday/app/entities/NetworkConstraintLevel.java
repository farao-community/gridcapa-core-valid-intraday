/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.entities;

import com.farao_community.farao.gridcapa_core_valid_intraday.api.exception.CoreValidIntradayInvalidDataException;

import java.util.Arrays;

public enum NetworkConstraintLevel {
    ONE(1),
    TWO(2),
    THREE(3),
    FOUR(4),
    FIVE(5),
    SIX(6),
    SEVEN(7),
    EIGHT(8),
    NINE(9),
    TEN(10);

    private final int level;

    NetworkConstraintLevel(final int value) {
        level = value;
    }

    public int getLevel() {
        return level;
    }

    public static NetworkConstraintLevel getByLevel(final int level) {
        return Arrays.stream(NetworkConstraintLevel.values())
                .filter(ncl -> ncl.getLevel() == level)
                .findFirst()
                .orElseThrow(() -> new CoreValidIntradayInvalidDataException("Value {" + level + "} is not a network constraint level value (1-10)"));
    }
}
