/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app;

import com.farao_community.farao.gridcapa_core_valid_intraday.api.exception.CoreValidIntradayInvalidDataException;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.dtos.CiaParameterDto;
import com.farao_community.farao.gridcapa_core_valid_intraday.app.services.CiaParameterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
@RequestMapping
public class CoreValidIntradayController {

    private static final String JSON_API_MIME_TYPE = "application/vnd.api+json";

    private final CiaParameterService ciaParameterService;

    public CoreValidIntradayController(final CiaParameterService ciaParameterService) {
        this.ciaParameterService = ciaParameterService;
    }

    @PutMapping(value = "/cia-parameters/", consumes = JSON_API_MIME_TYPE)
    @Operation(summary = "Update or insert the current cia parameter values from given json")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "The cia parameter values have been updated successfully"),
            @ApiResponse(responseCode = "201", description = "The cia parameter values have been created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid cia parameter values.")
    })
    public ResponseEntity<CiaParameterDto> upsertCiaParameters(@RequestBody final CiaParameterDto ciaParameterDto) {
        try {
            final Optional<CiaParameterDto> existingParameters = ciaParameterService.getParameters();
            final CiaParameterDto upsertParameters = ciaParameterService.upsertParameters(ciaParameterDto);
            if (existingParameters.isPresent()) {
                return ResponseEntity.ok().body(upsertParameters);
            } else {
                return ResponseEntity.status(HttpStatus.CREATED).body(upsertParameters);
            }
        } catch (CoreValidIntradayInvalidDataException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping(value = "/cia-parameters/", produces = JSON_API_MIME_TYPE)
    @Operation(summary = "Get the current cia parameter values in json")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "The current cia parameter values have been returned successfully"),
            @ApiResponse(responseCode = "204", description = "The current cia parameter values are not available")
    })
    public ResponseEntity<CiaParameterDto> getCiaParameters() {
        final Optional<CiaParameterDto> parameters = ciaParameterService.getParameters();
        return parameters.map(ciaParameterDto -> ResponseEntity.ok().body(ciaParameterDto))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
