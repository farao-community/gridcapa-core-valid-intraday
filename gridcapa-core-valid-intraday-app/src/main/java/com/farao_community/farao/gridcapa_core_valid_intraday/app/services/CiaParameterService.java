/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.services;

import com.farao_community.farao.gridcapa_core_valid_intraday.app.dtos.CiaParameterDto;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.entities.CiaParameter;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.entities.NetworkConstraintLevel;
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
        return getParameterFromDataBase().map(this::buildDto);
    }

    public CiaParameterDto saveOrUpdateParameters(CiaParameterDto dto) {
        final Optional<CiaParameter> parameterInternal = getParameterFromDataBase();
        final CiaParameter ciaParameter = parameterInternal.orElseGet(CiaParameter::new);
        ciaParameter.setTimestamp(dto.getStartDate());
        ciaParameter.setMinRam(dto.getMinRam());
        ciaParameter.setRedispatchCounterTrading(dto.getRdCt());
        ciaParameter.setNetworkConstraintLevel(NetworkConstraintLevel.getByLevel(dto.getConstraintLevel()));
        final CiaParameter ciaParameterSaved = ciaParameterRepository.saveAndFlush(ciaParameter);
        return buildDto(ciaParameterSaved);
    }

    private Optional<CiaParameter> getParameterFromDataBase() {
        return ciaParameterRepository.findAll().stream().findFirst();
    }

    private CiaParameterDto buildDto(CiaParameter ciaParameter) {
        return new CiaParameterDto(ciaParameter.getTimestamp(), ciaParameter.getNetworkConstraintLevel().getLevel(), ciaParameter.getRedispatchCounterTrading(), ciaParameter.getMinRam());
    }
}
