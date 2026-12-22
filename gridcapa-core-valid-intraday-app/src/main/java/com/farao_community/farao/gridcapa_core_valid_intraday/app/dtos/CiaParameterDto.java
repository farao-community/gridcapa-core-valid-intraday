/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.dtos;

import com.farao_community.farao.gridcapa_core_valid_intraday.api.OffsetDateTimeDeserializer;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.OffsetDateTimeSerializer;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.entities.NetworkConstraintLevel;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.OffsetDateTime;

public class CiaParameterDto {

    @JsonCreator
    public CiaParameterDto(final @JsonProperty("valid-from-date") OffsetDateTime timestamp, final @JsonProperty("constraintLevel") int constraintLevel, final @JsonProperty("RD/CT") int rdCt, final @JsonProperty("minRam") int minRam) {
        this.timestamp = timestamp;
        this.networkConstraintLevel = NetworkConstraintLevel.getByLevel(constraintLevel);
        this.redispatchCounterTrading = rdCt;
        this.minRam = minRam;
    }


    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    @JsonSerialize(using = OffsetDateTimeSerializer.class)
    @JsonDeserialize(using = OffsetDateTimeDeserializer.class)
    private OffsetDateTime timestamp;

    private NetworkConstraintLevel networkConstraintLevel;

    private int redispatchCounterTrading;

    private int minRam;

    public OffsetDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(final OffsetDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public NetworkConstraintLevel getNetworkConstraintLevel() {
        return networkConstraintLevel;
    }

    public void setNetworkConstraintLevel(final NetworkConstraintLevel networkConstraintLevel) {
        this.networkConstraintLevel = networkConstraintLevel;
    }

    public int getRedispatchCounterTrading() {
        return redispatchCounterTrading;
    }

    public void setRedispatchCounterTrading(final int redispatchCounterTrading) {
        this.redispatchCounterTrading = redispatchCounterTrading;
    }

    public int getMinRam() {
        return minRam;
    }

    public void setMinRam(final int minRam) {
        this.minRam = minRam;
    }
}
