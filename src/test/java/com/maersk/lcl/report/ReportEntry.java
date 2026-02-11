package com.maersk.lcl.report;

import com.maersk.lcl.compare.ContractRateComparator;
public class ReportEntry {
    public final int testNumber;
    public final String section;
    public final String prefix;
    public final ContractRateComparator.ComparisonResult result;

    public ReportEntry(int testNumber, String section, String prefix, ContractRateComparator.ComparisonResult result) {
        this.testNumber = testNumber;
        this.section = section;
        this.prefix = prefix;
        this.result = result;
    }
}