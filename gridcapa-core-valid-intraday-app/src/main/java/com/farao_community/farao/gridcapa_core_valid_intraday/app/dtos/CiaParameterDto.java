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
    public CiaParameterDto(final @JsonProperty("valid-from-date") OffsetDateTime startDate, final @JsonProperty("constraint-level") int constraintLevel, final @JsonProperty("rd-ct") int rdCt, final @JsonProperty("min-ram") int minRam) {
        this.startDate = startDate;
        this.constraintLevel = NetworkConstraintLevel.getByLevel(constraintLevel);
        this.rdCt = rdCt;
        this.minRam = minRam;
    }

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    @JsonSerialize(using = OffsetDateTimeSerializer.class)
    @JsonDeserialize(using = OffsetDateTimeDeserializer.class)
    private OffsetDateTime startDate;

    private NetworkConstraintLevel constraintLevel;

    private int rdCt;

    private int minRam;

    public OffsetDateTime getStartDate() {
        return startDate;
    }

    public void setStartDate(final OffsetDateTime startDate) {
        this.startDate = startDate;
    }

    public NetworkConstraintLevel getConstraintLevel() {
        return constraintLevel;
    }

    public void setConstraintLevel(final NetworkConstraintLevel constraintLevel) {
        this.constraintLevel = constraintLevel;
    }

    public int getRdCt() {
        return rdCt;
    }

    public void setRdCt(final int rdCt) {
        this.rdCt = rdCt;
    }

    public int getMinRam() {
        return minRam;
    }

    public void setMinRam(final int minRam) {
        this.minRam = minRam;
    }
}
