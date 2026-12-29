/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.entities;

import com.farao_community.farao.gridcapa_core_valid_intraday.api.exception.CoreValidIntradayInvalidDataException;

import java.math.BigDecimal;
import java.util.Arrays;

public enum NetworkConstraintLevel {
    ONE(1, bdValueOf(100)),
    TWO(2, bdValueOf(99)),
    THREE(3, bdValueOf(98)),
    FOUR(4, bdValueOf(97)),
    FIVE(5, bdValueOf(96)),
    SIX(6, bdValueOf(95)),
    SEVEN(7, bdValueOf(94)),
    EIGHT(8, bdValueOf(93)),
    NINE(9, bdValueOf(92)),
    TEN(10, bdValueOf(90));

    private static BigDecimal bdValueOf(int value) {
        return BigDecimal.valueOf(value);
    }

    private final int level;
    private final BigDecimal chargeRateLimit;

    NetworkConstraintLevel(final int value, final BigDecimal limit) {
        level = value;
        chargeRateLimit = limit;
    }

    public int getLevel() {
        return level;
    }

    public BigDecimal getChargeRateLimit() {
        return chargeRateLimit;
    }

    public static NetworkConstraintLevel getByLevel(final int level) {
        return Arrays.stream(NetworkConstraintLevel.values())
                .filter(ncl -> ncl.getLevel() == level)
                .findFirst()
                .orElseThrow(() -> new CoreValidIntradayInvalidDataException("Value {" + level + "} is not a network constraint level value (1-10)"));
    }
}
