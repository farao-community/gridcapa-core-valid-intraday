/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.entities;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class CiaParameterTest {

    @Test
    void testCreation() {
        final CiaParameter ciaParameter = new CiaParameter();

        final long id = 1L;
        final int minRam = 20;
        final NetworkConstraintLevel nine = NetworkConstraintLevel.NINE;
        final int redispatchCounterTrading = 4500;
        final OffsetDateTime now = OffsetDateTime.now();
        ciaParameter.setId(id);
        ciaParameter.setMinRam(minRam);
        ciaParameter.setNetworkConstraintLevel(nine);
        ciaParameter.setRedispatchCounterTrading(redispatchCounterTrading);
        ciaParameter.setTimestamp(now);
        assertThat(ciaParameter.getId()).isEqualTo(id);
        assertThat(ciaParameter.getMinRam()).isEqualTo(minRam);
        assertThat(ciaParameter.getNetworkConstraintLevel()).isEqualTo(nine);
        assertThat(ciaParameter.getRedispatchCounterTrading()).isEqualTo(redispatchCounterTrading);
        assertThat(ciaParameter.getTimestamp()).isEqualTo(now);

    }
}
