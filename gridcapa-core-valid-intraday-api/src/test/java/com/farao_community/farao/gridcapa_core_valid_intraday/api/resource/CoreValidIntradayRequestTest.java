/*
 * Copyright (c) 2025, RTE (http://www.rte-france.com)
 *  This Source Code Form is subject to the terms of the Mozilla Public
 *  License, v. 2.0. If a copy of the MPL was not distributed with this
 *  file, You can obtain one at http://mozilla.org/MPL/2.0/.
 *
 */

package com.farao_community.farao.gridcapa_core_valid_intraday.api.resource;

import com.farao_community.farao.gridcapa.task_manager.api.TaskParameterDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author Marc Schwitzguebel {@literal <marc.schwitzguebel_externe at rte-france.com>}
 */
class CoreValidIntradayRequestTest {

    private CoreValidIntradayFileResource cnecRam;
    private CoreValidIntradayFileResource vertices;
    private CoreValidIntradayFileResource cgm;
    private CoreValidIntradayFileResource glsk;
    private CoreValidIntradayFileResource ciaCrac;
    private CoreValidIntradayFileResource mergedCnec;
    private CoreValidIntradayFileResource marketPoint;
    private CoreValidIntradayFileResource pra;
    private OffsetDateTime dateTime;
    private ArrayList<TaskParameterDto> taskParameterList;

    @BeforeEach
    void setUp() {
        cnecRam = new CoreValidIntradayFileResource("cnecRam.txt", "http://path/to/cnecRam/file");
        vertices = new CoreValidIntradayFileResource("vertices.txt", "http://path/to/vertice/file");
        cgm = new CoreValidIntradayFileResource("network.txt", "http://path/to/cgm/file");
        glsk = new CoreValidIntradayFileResource("glsk.txt", "http://path/to/glsk/file");
        ciaCrac =  new CoreValidIntradayFileResource("snec.txt", "http://path/to/snec/file");
        mergedCnec = new CoreValidIntradayFileResource("mergedCnec.txt", "http://path/to/mergedCnec/file");
        marketPoint = new CoreValidIntradayFileResource("marketPoint.txt", "http://path/to/marketPoint/file");
        pra = new CoreValidIntradayFileResource("pra.txt", "http://path/to/pra/file");
        dateTime = OffsetDateTime.parse("2025-10-01T00:30Z");
        taskParameterList = new ArrayList<>();
    }

    @Test
    void checkManualCoreValidRequest() {
        CoreValidIntradayRequest coreValidIntradayRequest = new CoreValidIntradayRequest("id", "runId", dateTime, cnecRam, vertices, cgm, glsk, ciaCrac, mergedCnec, marketPoint, pra, taskParameterList);
        assertNotNull(coreValidIntradayRequest);
        assertEquals("id", coreValidIntradayRequest.getId());
        assertEquals("runId", coreValidIntradayRequest.getCurrentRunId());
        assertEquals("2025-10-01T00:30Z", coreValidIntradayRequest.getTimestamp().toString());
        assertEquals("cnecRam.txt", coreValidIntradayRequest.getCnecRam().getFilename());
        assertEquals("vertices.txt", coreValidIntradayRequest.getVertices().getFilename());
        assertEquals("network.txt", coreValidIntradayRequest.getCgm().getFilename());
        assertEquals("glsk.txt", coreValidIntradayRequest.getGlsk().getFilename());
        assertEquals("mergedCnec.txt", coreValidIntradayRequest.getMergedCnec().getFilename());
        assertEquals("snec.txt", coreValidIntradayRequest.getCiaCrac().getFilename());
        assertEquals("marketPoint.txt", coreValidIntradayRequest.getMarketPoint().getFilename());
        assertEquals("pra.txt", coreValidIntradayRequest.getPra().getFilename());
        assertEquals("http://path/to/mergedCnec/file", coreValidIntradayRequest.getMergedCnec().getUrl());
        assertFalse(coreValidIntradayRequest.getLaunchedAutomatically());
    }

    @Test
    void checkAutoCoreValidRequest() {
        CoreValidIntradayRequest coreValidIntradayRequest = new CoreValidIntradayRequest("id", "runId", dateTime, cnecRam, vertices, cgm, glsk, ciaCrac, mergedCnec, marketPoint, pra, taskParameterList, true);
        assertTrue(coreValidIntradayRequest.getLaunchedAutomatically());
    }

}
