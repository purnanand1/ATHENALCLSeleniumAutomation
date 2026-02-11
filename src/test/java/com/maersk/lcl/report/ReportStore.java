package com.maersk.lcl.report;

import com.maersk.lcl.compare.ContractRateComparator;

import java.util.ArrayList;
import java.util.List;

public class ReportStore {
    public static final List<ReportEntry> entries = new ArrayList<>();

    public static void add(int testNumber, String section, String prefix, ContractRateComparator.ComparisonResult result) {
        entries.add(new ReportEntry(testNumber, section, prefix, result));
    }

    public static void clear() {
        entries.clear();
    }
}