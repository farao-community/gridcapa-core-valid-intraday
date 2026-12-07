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

public final class IvasByCnecForTimestamp {

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    @JsonSerialize(using = OffsetDateTimeSerializer.class)
    @JsonDeserialize(using = OffsetDateTimeDeserializer.class)
    private final OffsetDateTime timestamp;
    private final List<IvaByCnec> ivasByCnec;

    @JsonCreator
    public IvasByCnecForTimestamp(OffsetDateTime timestamp,
                                  List<IvaByCnec> ivasByCnec) {
        this.timestamp = timestamp;
        this.ivasByCnec = ivasByCnec;
    }

    public OffsetDateTime getTimestamp() {
        return timestamp;
    }

    public List<IvaByCnec> getIvasByCnec() {
        return ivasByCnec;
    }
}
