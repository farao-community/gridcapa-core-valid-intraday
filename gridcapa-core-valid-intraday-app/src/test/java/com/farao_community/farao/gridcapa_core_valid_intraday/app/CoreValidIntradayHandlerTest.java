/*
 * Copyright (c) 2025, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app;

import com.farao_community.farao.gridcapa_core_valid_intraday.api.resource.CoreValidIntradayRequest;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.entities.CiaParameter;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.entities.NetworkConstraintLevel;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.repositories.CiaParameterRepository;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.services.FileExporter;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Objects;

import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.TestUtils.TEST_TIMESTAMP;
import static com.farao_community.farao.gridcapa_core_valid_intraday.app.utils.TestUtils.createFileResource;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
class CoreValidIntradayHandlerTest {

    @Autowired
    private CoreValidIntradayHandler coreValidIntradayHandler;

    @MockitoBean
    private FileExporter fileExporter;

    @Autowired
    CiaParameterRepository ciaParameterRepository;

    private CoreValidIntradayRequest request;

    @BeforeEach
    void prepareRequestMock() {
        request = mock(CoreValidIntradayRequest.class);
        when(request.getTimestamp()).thenReturn(TEST_TIMESTAMP);
        when(request.getCgm()).thenReturn(createFileResource("network", Objects.requireNonNull(getClass().getResource("/shift/network_12nodes_disconnected_hvdc.uct"))));
        when(request.getCnecRam()).thenReturn(createFileResource("branches", Objects.requireNonNull(getClass().getResource("/full-test-case/2019-01-08-0000-FID2-645-INIT_VIRG_REFBAL_PRES_FBPARAMS-v3.xml"))));
        when(request.getGlsk()).thenReturn(createFileResource("glsk", Objects.requireNonNull(getClass().getResource("/shift/glsk_proportional_12nodes_hvdc.xml"))));
        when(request.getMergedCnec()).thenReturn(createFileResource("crac", Objects.requireNonNull(getClass().getResource("/full-test-case/12nodes_pst_topo_frm_cbcora_elementName.xml"))));
        when(request.getMarketPoint()).thenReturn(createFileResource("refprog", Objects.requireNonNull(getClass().getResource("/full-test-case/ref_prog_12nodes.xml"))));
        when(request.getVertices()).thenReturn(createFileResource("vertices", Objects.requireNonNull(getClass().getResource("/fake-vertice-PrefilterTest.csv"))));
    }

    @Test
    void handleCoreValidIntradayRequestThrowsTest() {
        ciaParameterRepository.deleteAll();
        Assertions.assertThatThrownBy(() -> coreValidIntradayHandler.handleCoreValidIntradayRequest(request))
                .hasMessage("No CIA parameters found");
    }

    @Test
    void handleCoreValidIntradayRequest() {
        CiaParameter ciaParameter = new CiaParameter();
        ciaParameter.setNetworkConstraintLevel(NetworkConstraintLevel.TEN);
        ciaParameter.setMinRam(200);
        ciaParameter.setTimestamp(TEST_TIMESTAMP);
        ciaParameter.setRedispatchCounterTrading(100);
        ciaParameterRepository.saveAndFlush(ciaParameter);
        coreValidIntradayHandler.handleCoreValidIntradayRequest(request);
        verify(fileExporter, times(1)).saveIvaForTimestamp(any());
    }

    @Test
    void handleCoreValidIntradayRequestWithCiaCrac() {
        when(request.getCiaCrac()).thenReturn(createFileResource("crac", Objects.requireNonNull(getClass().getResource("/full-test-case/12nodes_pst_topo_frm_cbcora_elementName_CIA_CRAC_version.xml"))));
        handleCoreValidIntradayRequest();
    }
}
