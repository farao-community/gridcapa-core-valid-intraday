/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.api.resource;

import com.farao_community.farao.gridcapa_core_valid_intraday.api.OffsetDateTimeDeserializer;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.OffsetDateTimeSerializer;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.OffsetDateTime;
import java.util.List;

public final class IvasByCnecAndVertexForTimestamp {

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    @JsonSerialize(using = OffsetDateTimeSerializer.class)
    @JsonDeserialize(using = OffsetDateTimeDeserializer.class)
    private final OffsetDateTime timestamp;
    private final List<IvaByCnecAndVertex> ivasByCnecAndVertex;

    @JsonCreator
    public IvasByCnecAndVertexForTimestamp(OffsetDateTime timestamp,
                                           List<IvaByCnecAndVertex> ivasByCnec) {
        this.timestamp = timestamp;
        this.ivasByCnecAndVertex = ivasByCnec;
    }

    public OffsetDateTime getTimestamp() {
        return timestamp;
    }

    public List<IvaByCnecAndVertex> getIvasByCnecAndVertex() {
        return ivasByCnecAndVertex;
    }
}
