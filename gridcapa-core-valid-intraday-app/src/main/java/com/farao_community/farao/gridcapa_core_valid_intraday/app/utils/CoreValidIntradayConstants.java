package com.farao_community.farao.gridcapa_core_valid_intraday.app.utils;

import java.time.format.DateTimeFormatter;

public final class CoreValidIntradayConstants {

    private CoreValidIntradayConstants() {
        // utility class
    }

    public static final String XIIDM = "XIIDM";
    public static final String MINIO_PATH_SEPARATOR = "/";
    public static final String FRENCH_TSO_EIC = "10YFR-RTE------C";
    public static final String FRENCH_OPERATOR = "FR";
    public static final String IVA_RESULT = "IVA-RESULT";
    public static final DateTimeFormatter MINIO_DESTINATION_PATH_FORMAT = DateTimeFormatter.ofPattern("yyyy'/'MM'/'dd'/'HH_mm'/'");
    public static final String IVA_BRANCH_JSON_FILE_NAME = "ivaBranch.json";
}
