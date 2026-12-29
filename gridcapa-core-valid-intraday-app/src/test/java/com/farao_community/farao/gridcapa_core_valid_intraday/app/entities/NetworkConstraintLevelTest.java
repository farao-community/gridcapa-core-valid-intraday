/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.entities;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatException;

class NetworkConstraintLevelTest {

    @Test
    void getLevelTest() {
        assertThat(NetworkConstraintLevel.ONE.getLevel()).isEqualTo(1);
        assertThat(NetworkConstraintLevel.TWO.getLevel()).isEqualTo(2);
        assertThat(NetworkConstraintLevel.THREE.getLevel()).isEqualTo(3);
        assertThat(NetworkConstraintLevel.FOUR.getLevel()).isEqualTo(4);
        assertThat(NetworkConstraintLevel.FIVE.getLevel()).isEqualTo(5);
        assertThat(NetworkConstraintLevel.SIX.getLevel()).isEqualTo(6);
        assertThat(NetworkConstraintLevel.SEVEN.getLevel()).isEqualTo(7);
        assertThat(NetworkConstraintLevel.EIGHT.getLevel()).isEqualTo(8);
        assertThat(NetworkConstraintLevel.NINE.getLevel()).isEqualTo(9);
        assertThat(NetworkConstraintLevel.TEN.getLevel()).isEqualTo(10);
    }

    @Test
    void getLimitTest() {
        assertExpectedChargeLimit(NetworkConstraintLevel.ONE, 100);
        assertExpectedChargeLimit(NetworkConstraintLevel.TWO, 99);
        assertExpectedChargeLimit(NetworkConstraintLevel.THREE, 98);
        assertExpectedChargeLimit(NetworkConstraintLevel.FOUR, 97);
        assertExpectedChargeLimit(NetworkConstraintLevel.FIVE, 96);
        assertExpectedChargeLimit(NetworkConstraintLevel.SIX, 95);
        assertExpectedChargeLimit(NetworkConstraintLevel.SEVEN, 94);
        assertExpectedChargeLimit(NetworkConstraintLevel.EIGHT, 93);
        assertExpectedChargeLimit(NetworkConstraintLevel.NINE, 92);
        assertExpectedChargeLimit(NetworkConstraintLevel.TEN, 90);
    }

    private static void assertExpectedChargeLimit(final NetworkConstraintLevel constraintLevel,
                                                                         final int value) {
        assertThat(constraintLevel.getChargeRateLimit()).isEqualTo(getExpectedFromInt(value));
    }

    private static BigDecimal getExpectedFromInt(int value) {
        return BigDecimal.valueOf(value);
    }

    @Test
    void getByLevelTest() {
        assertThat(NetworkConstraintLevel.getByLevel(1)).isEqualTo(NetworkConstraintLevel.ONE);
        assertThat(NetworkConstraintLevel.getByLevel(2)).isEqualTo(NetworkConstraintLevel.TWO);
        assertThat(NetworkConstraintLevel.getByLevel(3)).isEqualTo(NetworkConstraintLevel.THREE);
        assertThat(NetworkConstraintLevel.getByLevel(4)).isEqualTo(NetworkConstraintLevel.FOUR);
        assertThat(NetworkConstraintLevel.getByLevel(5)).isEqualTo(NetworkConstraintLevel.FIVE);
        assertThat(NetworkConstraintLevel.getByLevel(6)).isEqualTo(NetworkConstraintLevel.SIX);
        assertThat(NetworkConstraintLevel.getByLevel(7)).isEqualTo(NetworkConstraintLevel.SEVEN);
        assertThat(NetworkConstraintLevel.getByLevel(8)).isEqualTo(NetworkConstraintLevel.EIGHT);
        assertThat(NetworkConstraintLevel.getByLevel(9)).isEqualTo(NetworkConstraintLevel.NINE);
        assertThat(NetworkConstraintLevel.getByLevel(10)).isEqualTo(NetworkConstraintLevel.TEN);
    }

    @Test
    void getByLevelThrowingTest() {
        assertThatException().isThrownBy(() -> NetworkConstraintLevel.getByLevel(0)).withMessage("Value {0} is not a network constraint level value (1-10)");
        assertThatException().isThrownBy(() -> NetworkConstraintLevel.getByLevel(11)).withMessage("Value {11} is not a network constraint level value (1-10)");
    }
}
