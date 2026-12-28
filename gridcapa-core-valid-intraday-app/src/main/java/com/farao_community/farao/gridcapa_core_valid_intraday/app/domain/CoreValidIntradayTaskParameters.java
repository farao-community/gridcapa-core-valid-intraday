/*
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.farao_community.farao.gridcapa_core_valid_intraday.app.domain;

import com.farao_community.farao.gridcapa.task_manager.api.TaskParameterDto;
import com.farao_community.farao.gridcapa_core_valid_intraday.api.exception.CoreValidIntradayInvalidDataException;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

public class CoreValidIntradayTaskParameters {

    private static final Logger LOGGER = LoggerFactory.getLogger(CoreValidIntradayTaskParameters.class);
    private static final String KEY_VALUE_FORMAT = "%n\t\"%s\": %s";

    private static final String MAX_SELECTED_VERTICES = "MAX_SELECTED_VERTICES";
    private static final String MARGIN_FOR_PREFILTER = "MARGIN_FOR_PREFILTER";
    private static final String IS_HISTORIC_FILTER_ACTIVE = "IS_HISTORIC_FILTER_ACTIVE";
    private static final String IS_HUB_CAPACITY_FILTER_ACTIVE = "IS_HUB_CAPACITY_FILTER_ACTIVE";
    private static final String FRM_MARGIN_PERCENTAGE = "FRM_MARGIN_PERCENTAGE";
    private static final String MIN_RAM_MCCC = "MIN_RAM_MCCC";
    private static final String PONDERATION_CLOSEST = "PONDERATION_CLOSEST";
    private static final String PONDERATION_ANGLE = "PONDERATION_ANGLE";
    private static final String PONDERATION_CONSTRAINED = "PONDERATION_CONSTRAINED";
    private static final String RAM_MARGIN = "RAM_MARGIN";
    private static final String MERGE_ANGLE = "MERGE_ANGLE";
    private static final String FR_CNEC_COUNT_LIMIT = "FR_CNEC_COUNT_LIMIT";
    private static final String IS_CALCULATE_DELTA_NP_HUB = "IS_CALCULATE_DELTA_NP_HUB";

    private int maxSelectedVertices;
    private int marginForPrefilter;
    private boolean isHistoricFilterActive;
    private boolean isHubCapacityFilterActive;
    private int frmMarginPercentage;
    private int minRamMccc;
    private int ponderationClosest;
    private int ponderationAngle;
    private int ponderationConstrained;
    private int ramMargin;
    private double mergeAngle;
    private int frenchCnecCountLimit;
    private boolean shouldCalculate;

    public CoreValidIntradayTaskParameters(final List<TaskParameterDto> parameters) {
        final List<String> errors = new ArrayList<>();
        for (TaskParameterDto parameter : parameters) {
            switch (parameter.getId()) {
                case MAX_SELECTED_VERTICES -> maxSelectedVertices = validateIsPositiveIntegerAndGet(parameter, errors);
                case MARGIN_FOR_PREFILTER -> marginForPrefilter = validateIsPositiveIntegerAndGet(parameter, errors);
                case IS_HISTORIC_FILTER_ACTIVE -> isHistoricFilterActive = validateIsBooleanAndGet(parameter, errors);
                case IS_HUB_CAPACITY_FILTER_ACTIVE -> isHubCapacityFilterActive = validateIsBooleanAndGet(parameter, errors);
                case FRM_MARGIN_PERCENTAGE -> frmMarginPercentage = validateIsPositiveIntegerAndGet(parameter, errors);
                case MIN_RAM_MCCC -> minRamMccc = validateIsPositiveIntegerAndGet(parameter, errors);
                case PONDERATION_CLOSEST -> ponderationClosest = validateIsPositiveIntegerAndGet(parameter, errors);
                case PONDERATION_ANGLE -> ponderationAngle = validateIsPositiveIntegerAndGet(parameter, errors);
                case PONDERATION_CONSTRAINED -> ponderationConstrained = validateIsPositiveIntegerAndGet(parameter, errors);
                case RAM_MARGIN -> ramMargin = validateIsPositiveIntegerAndGet(parameter, errors);
                case MERGE_ANGLE -> mergeAngle = validateIsDoubleAndGet(parameter, errors);
                case FR_CNEC_COUNT_LIMIT -> frenchCnecCountLimit = validateIsPositiveIntegerAndGet(parameter, errors);
                case IS_CALCULATE_DELTA_NP_HUB -> shouldCalculate = validateIsBooleanAndGet(parameter, errors);
                default -> LOGGER.warn("Unknown parameter {} (value: {}) will be ignored", parameter.getId(), parameter.getValue());
            }
        }
        if (!errors.isEmpty()) {
            String message = String.format("Validation of parameters failed. Failure reasons are: [\"%s\"].", String.join("\" ; \"", errors));
            throw new CoreValidIntradayInvalidDataException(message);
        }
    }

    private int validateIsIntegerAndGet(final TaskParameterDto parameter, final List<String> errors) {
        if ("INT".equals(parameter.getParameterType())) {
            final String value = parameter.getValue() != null ? parameter.getValue() : parameter.getDefaultValue();
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                errors.add(String.format("Parameter %s could not be parsed as integer (value: %s)", parameter.getId(), value));
            }
        } else {
            errors.add(String.format("Parameter %s was expected to be of type INT, got %s", parameter.getId(), parameter.getParameterType()));
        }
        return 0; // default return value, won't be used as this return can be reached only in case of validation error
    }

    private int validateIsPositiveIntegerAndGet(final TaskParameterDto parameter, final List<String> errors) {
        final int value = validateIsIntegerAndGet(parameter, errors);
        if (value < 0) {
            errors.add(String.format("Parameter %s should be positive (value: %s)", parameter.getId(), parameter.getValue()));
            return 0; // default return value, won't be used as this return can be reached only in case of validation error
        }
        return value;
    }

    private boolean validateIsBooleanAndGet(final TaskParameterDto parameter, final List<String> errors) {
        if ("BOOLEAN".equals(parameter.getParameterType())) {
            final String value = parameter.getValue() != null ? parameter.getValue() : parameter.getDefaultValue();
            return Boolean.parseBoolean(value);
        } else {
            errors.add(String.format("Parameter %s was expected to be of type BOOLEAN, got %s", parameter.getId(), parameter.getParameterType()));
            return false; // default return value, won't be used as this return can be reached only in case of validation error
        }
    }

    private double validateIsDoubleAndGet(final TaskParameterDto parameter, final List<String> errors) {
        if ("DOUBLE".equals(parameter.getParameterType())) {
            final String value = parameter.getValue() != null ? parameter.getValue() : parameter.getDefaultValue();
            try {
                return Double.parseDouble(value);
            } catch (NullPointerException | NumberFormatException e) {
                errors.add(String.format("Parameter %s could not be parsed as double (value: %s)", parameter.getId(), value));
            }
        } else {
            errors.add(String.format("Parameter %s was expected to be of type DOUBLE, got %s", parameter.getId(), parameter.getParameterType()));
        }
        return 0; // default return value, won't be used as this return can be reached only in case of validation error
    }

    public int getMaxSelectedVertices() {
        return maxSelectedVertices;
    }

    public int getMarginForPrefilter() {
        return marginForPrefilter;
    }

    public boolean isHistoricFilterActive() {
        return isHistoricFilterActive;
    }

    public boolean isHubCapacityFilterActive() {
        return isHubCapacityFilterActive;
    }

    public int getFrmMarginPercentage() {
        return frmMarginPercentage;
    }

    public int getMinRamMccc() {
        return minRamMccc;
    }

    public int getPonderationClosest() {
        return ponderationClosest;
    }

    public int getPonderationAngle() {
        return ponderationAngle;
    }

    public int getPonderationConstrained() {
        return ponderationConstrained;
    }

    public int getRamMargin() {
        return ramMargin;
    }

    public double getMergeAngle() {
        return mergeAngle;
    }

    public int getFrenchCnecCountLimit() {
        return frenchCnecCountLimit;
    }

    public boolean shouldCalculate() {
        return shouldCalculate;
    }

    public String toString() {
        return ToStringBuilder.reflectionToString(this, ToStringStyle.SHORT_PREFIX_STYLE);
    }

    public String toJsonString() {
        final List<String> appender = new ArrayList<>();
        appender.add(String.format(KEY_VALUE_FORMAT, MAX_SELECTED_VERTICES, maxSelectedVertices));
        appender.add(String.format(KEY_VALUE_FORMAT, MARGIN_FOR_PREFILTER, marginForPrefilter));
        appender.add(String.format(KEY_VALUE_FORMAT, IS_HISTORIC_FILTER_ACTIVE, isHistoricFilterActive));
        appender.add(String.format(KEY_VALUE_FORMAT, IS_HUB_CAPACITY_FILTER_ACTIVE, isHubCapacityFilterActive));
        appender.add(String.format(KEY_VALUE_FORMAT, FRM_MARGIN_PERCENTAGE, frmMarginPercentage));
        appender.add(String.format(KEY_VALUE_FORMAT, MIN_RAM_MCCC, minRamMccc));
        appender.add(String.format(KEY_VALUE_FORMAT, PONDERATION_CLOSEST, ponderationClosest));
        appender.add(String.format(KEY_VALUE_FORMAT, PONDERATION_ANGLE, ponderationAngle));
        appender.add(String.format(KEY_VALUE_FORMAT, PONDERATION_CONSTRAINED, ponderationConstrained));
        appender.add(String.format(KEY_VALUE_FORMAT, RAM_MARGIN, ramMargin));
        appender.add(String.format(KEY_VALUE_FORMAT, MERGE_ANGLE, mergeAngle));
        appender.add(String.format(KEY_VALUE_FORMAT, FR_CNEC_COUNT_LIMIT, frenchCnecCountLimit));
        appender.add(String.format(KEY_VALUE_FORMAT, IS_CALCULATE_DELTA_NP_HUB, shouldCalculate));
        return String.format("{%s%n}", String.join(", ", appender));
    }
}
