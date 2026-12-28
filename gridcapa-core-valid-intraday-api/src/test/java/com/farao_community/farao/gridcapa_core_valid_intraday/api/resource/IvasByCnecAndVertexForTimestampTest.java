/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.api.resource;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IvasByCnecAndVertexForTimestampTest {

    @Test
    void testCreation() {
        final IvaByCnecAndVertex iva1 = new IvaByCnecAndVertex("id1", "vId1", BigDecimal.ONE);
        final IvaByCnecAndVertex iva2 = new IvaByCnecAndVertex("id2", "vId2", BigDecimal.ZERO);
        final IvaByCnecAndVertex iva3 = new IvaByCnecAndVertex("id3", "vId3", BigDecimal.TEN);
        final OffsetDateTime now = OffsetDateTime.now();
        final IvasByCnecAndVertexForTimestamp ivas = new IvasByCnecAndVertexForTimestamp(now, List.of(iva1, iva2, iva3));
        assertEquals(now, ivas.getTimestamp());
        assertEquals(3, ivas.getIvasByCnecAndVertex().size());
    }
}
