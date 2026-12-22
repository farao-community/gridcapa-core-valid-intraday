/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "cia-parameter")
public class CiaParameter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private long id;

    @Column(name = "timestamp", nullable = false)
    private OffsetDateTime timestamp;

    @Enumerated(EnumType.STRING)
    @Column(name = "network-constraint-level", length = 5, nullable = false)
    private NetworkConstraintLevel networkConstraintLevel;

    @Column(name = "rd-ct", nullable = false)
    private int redispatchCounterTrading;

    @Column(name = "min-ram", nullable = false)
    private int minRam;

    public long getId() {
        return id;
    }

    public void setId(final long id) {
        this.id = id;
    }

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
