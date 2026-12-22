/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.services;

import com.farao_community.farao.gridcapa_core_valid_intraday.app.dtos.CiaParameterDto;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.entities.CiaParameter;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.repositories.CiaParameterRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class CiaParameterService {

    private final CiaParameterRepository ciaParameterRepository;

    public CiaParameterService(CiaParameterRepository ciaParameterRepository) {
        this.ciaParameterRepository = ciaParameterRepository;
    }

    public Optional<CiaParameterDto> getParameters() {
        return getParameterInternal().map(this::buildDto);
    }

    public CiaParameterDto upsertParameters(CiaParameterDto dto) {
        final Optional<CiaParameter> parameterInternal = getParameterInternal();
        final CiaParameter ciaParameter = parameterInternal.orElseGet(CiaParameter::new);
        ciaParameter.setTimestamp(dto.getTimestamp());
        ciaParameter.setMinRam(dto.getMinRam());
        ciaParameter.setRedispatchCounterTrading(dto.getRedispatchCounterTrading());
        ciaParameter.setNetworkConstraintLevel(dto.getNetworkConstraintLevel());
        final CiaParameter ciaParameterSaved = ciaParameterRepository.saveAndFlush(ciaParameter);
        return buildDto(ciaParameterSaved);
    }

    private Optional<CiaParameter> getParameterInternal() {
        return ciaParameterRepository.findAll().stream().findFirst();
    }

    private CiaParameterDto buildDto(CiaParameter ciaParameter) {
        return new CiaParameterDto(ciaParameter.getTimestamp(), ciaParameter.getNetworkConstraintLevel().getLevel(), ciaParameter.getRedispatchCounterTrading(), ciaParameter.getMinRam());
    }
}
