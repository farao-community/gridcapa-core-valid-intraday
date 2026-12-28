/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.api.resource;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IvaByCnecTest {

    @Test
    void testConstructor() {
        final String cnecId = "testId";
        final String vertexId = "testVertexId";
        final BigDecimal iva = BigDecimal.valueOf(33, 666);
        final IvaByCnecAndVertex test = new IvaByCnecAndVertex(cnecId, vertexId, iva);
        assertEquals(iva, test.iva());
        assertEquals(cnecId, test.cnecId());
        assertEquals(vertexId, test.vertexId());
    }
}
