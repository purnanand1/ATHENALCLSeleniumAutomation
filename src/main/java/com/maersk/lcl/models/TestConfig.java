package com.maersk.lcl.models;

import java.util.List;

/**
 * Test configuration model populated from Excel.
 * Exposes UPPER_SNAKE_CASE fields as requested:
 *   - KEY_COLS
 *   - COMPARE_COLUMNS
 */
public class TestConfig {

    public String testCaseNo;
    public String testCaseName;

    // Requested field names (from Excel)
    public List<String> KEY_COLS;
    public List<String> COMPARE_COLUMNS;

    // Optional camelCase aliases if some parts of the code still use them
    public List<String> keyColumns;
    public List<String> compareColumns;

    @Override
    public String toString() {
        return "TestConfig{" +
                "testCaseNo='" + testCaseNo + '\'' +
                ", testCaseName='" + testCaseName + '\'' +
                ", KEY_COLS=" + KEY_COLS +
                ", COMPARE_COLUMNS=" + COMPARE_COLUMNS +
                '}';
    }
}