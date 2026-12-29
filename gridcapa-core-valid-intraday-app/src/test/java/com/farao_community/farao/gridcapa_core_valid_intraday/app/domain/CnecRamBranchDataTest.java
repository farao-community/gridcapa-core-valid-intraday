/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.domain;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CnecRamBranchDataTest {

    private static final String TEST_ID = "testId";
    private static final int RAM_0_CORE = 100;
    private static final int RAM = 1200;
    private static final int AMR = 200;
    private static final float F_MAX = 300;

    @Test
    void testCnecRamBranchData() {
        final BigDecimal value1 = BigDecimal.valueOf(0.00123);
        final BigDecimal value2 = BigDecimal.valueOf(0.00456);
        final BigDecimal value3 = BigDecimal.valueOf(0.00789);
        final String code1 = "AA";
        final String code2 = "BB";
        final String code3 = "CC";
        Map<String, BigDecimal> ptdfs = Map.of(code1, value1, code2, value2, code3, value3);
        final boolean isLimiting = true;
        final boolean isFrench = true;
        final boolean isBaseCase = true;
        CnecRamBranchData cnecRamBranchData = new CnecRamBranchData(TEST_ID, RAM_0_CORE, AMR, RAM, isLimiting, isFrench, isBaseCase, F_MAX, ptdfs);
        Assertions.assertThat(cnecRamBranchData).isNotNull();
        Assertions.assertThat(cnecRamBranchData.branchId())
                .isEqualTo(TEST_ID);
        assertThat(cnecRamBranchData.ram0Core())
                .isEqualTo(cnecRamBranchData.getRam0Core())
                .isEqualTo(RAM_0_CORE);
        assertThat(cnecRamBranchData.amr())
                .isEqualTo(cnecRamBranchData.getAmr())
                .isEqualTo(AMR);
        Assertions.assertThat(cnecRamBranchData.ram()).isEqualTo(RAM);
        Assertions.assertThat(cnecRamBranchData.fMax()).isEqualTo(F_MAX);
        Assertions.assertThat(cnecRamBranchData.isFrench()).isTrue();
        Assertions.assertThat(cnecRamBranchData.isPresolved()).isTrue();
        Assertions.assertThat(cnecRamBranchData.isBaseCase()).isTrue();
        Assertions.assertThat(cnecRamBranchData.getPtdfValues())
                .isEqualTo(cnecRamBranchData.ptdfValues())
                .isEqualTo(ptdfs);
        assertThat(cnecRamBranchData.getPtdfValue(code1)).isEqualTo(value1);
        assertThat(cnecRamBranchData.getPtdfValue(code2)).isEqualTo(value2);
        assertThat(cnecRamBranchData.getPtdfValue(code3)).isEqualTo(value3);
    }
}
