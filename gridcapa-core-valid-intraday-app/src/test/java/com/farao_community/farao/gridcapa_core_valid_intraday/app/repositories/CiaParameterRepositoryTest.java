/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.repositories;

import com.farao_community.farao.gridcapa_core_valid_intraday.app.entities.CiaParameter;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.entities.NetworkConstraintLevel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class CiaParameterRepositoryTest {

    @Autowired
    CiaParameterRepository ciaParameterRepository;

    @Test
    void testCreateAndUpdateRoundtrip() {
        final CiaParameter ciaParameter = new CiaParameter();

        final int minRam = 20;
        final NetworkConstraintLevel nine = NetworkConstraintLevel.NINE;
        final int redispatchCounterTrading = 4500;
        final OffsetDateTime now = OffsetDateTime.of(2026, 12, 22, 10, 43, 0, 0, ZoneOffset.UTC);
        ciaParameter.setMinRam(minRam);
        ciaParameter.setNetworkConstraintLevel(nine);
        ciaParameter.setRedispatchCounterTrading(redispatchCounterTrading);
        ciaParameter.setTimestamp(now);

        ciaParameterRepository.saveAndFlush(ciaParameter);

        final List<CiaParameter> all = ciaParameterRepository.findAll();
        assertThat(all).isNotEmpty()
                .hasSize(1);

        final CiaParameter saved = all.getFirst();
        assertThat(saved.getTimestamp()).isEqualTo(now);
        assertThat(saved.getNetworkConstraintLevel()).isEqualTo(nine);
        assertThat(saved.getRedispatchCounterTrading()).isEqualTo(redispatchCounterTrading);
        assertThat(saved.getMinRam()).isEqualTo(minRam);
        assertThat(saved.getId()).isNotZero();

        final OffsetDateTime before = OffsetDateTime.of(2025, 10, 21, 10, 43, 0, 0, ZoneOffset.UTC);
        final int minRam2 = 15;
        final int redispatchCounterTrading2 = 500;
        final NetworkConstraintLevel five = NetworkConstraintLevel.FIVE;
        saved.setTimestamp(before);
        saved.setMinRam(minRam2);
        saved.setNetworkConstraintLevel(five);
        saved.setRedispatchCounterTrading(redispatchCounterTrading2);

        final CiaParameter parameter = ciaParameterRepository.saveAndFlush(saved);

        assertThat(parameter.getTimestamp()).isEqualTo(before);
        assertThat(parameter.getNetworkConstraintLevel()).isEqualTo(five);
        assertThat(parameter.getRedispatchCounterTrading()).isEqualTo(redispatchCounterTrading2);
        assertThat(parameter.getMinRam()).isEqualTo(minRam2);
        assertThat(parameter.getId()).isNotZero();
    }
}
