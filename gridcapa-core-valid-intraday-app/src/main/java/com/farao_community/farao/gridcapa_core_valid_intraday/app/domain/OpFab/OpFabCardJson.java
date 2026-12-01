/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.domain.OpFab;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.apache.commons.lang3.builder.ToStringBuilder;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;

public class OpFabCardJson {
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public final String publisher = "GridCapa-valid";
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public final String process = "CoreValid";
    private final String processVersion;
    private final String processInstanceId;
    private final OpFabState state;
    private final long startDate;
    private final OpFabSeverity severity;
    private final I18nLabel title;
    private final I18nLabel summary;

    @JsonCreator
    public OpFabCardJson(final @JsonProperty("processVersion") String processVersion,
                         final @JsonProperty("processInstanceId") String processInstanceId,
                         final @JsonProperty("state") OpFabState state,
                         final @JsonProperty("startDate") LocalDate startDate,
                         final @JsonProperty("severity") OpFabSeverity severity,
                         final @JsonProperty("title") I18nLabel title,
                         final @JsonProperty("summary") I18nLabel summary
    ) {
        this.processVersion = Objects.requireNonNull(processVersion); // Which version of the OpFab process definition should be used?
        this.processInstanceId = Objects.requireNonNull(processInstanceId);
        this.state = Objects.requireNonNull(state); // Which state is the process currently in?
        this.startDate = dateToEpoch(startDate); // Number of milliseconds since Epoch
        this.severity = Objects.requireNonNull(severity); // INFO, WARN, ERROR/ALARM ?
        this.title = Objects.requireNonNull(title);
        this.summary = Objects.requireNonNull(summary);
    }

    public String getProcessVersion() {
        return processVersion;
    }

    public OpFabState getState() {
        return state;
    }

    public OpFabSeverity getSeverity() {
        return severity;
    }

    public String getPublisher() {
        return publisher;
    }

    public String getProcess() {
        return process;
    }

    public String getProcessInstanceId() {
        return processInstanceId;
    }

    public long getStartDate() {
        return startDate;
    }

    public I18nLabel getTitle() {
        return title;
    }

    public I18nLabel getSummary() {
        return summary;
    }

    @Override
    public String toString() {
        return ToStringBuilder.reflectionToString(this);
    }

    public static long dateToEpoch(final LocalDate startDate) {
        ZoneId zoneId = ZoneId.of("Europe/Paris");
        return startDate.atStartOfDay(zoneId).toInstant().toEpochMilli();
    }
}
