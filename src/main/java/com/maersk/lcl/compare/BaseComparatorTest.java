package com.maersk.lcl.compare;


import com.maersk.lcl.compare.ComparisonAsserts;
import com.maersk.lcl.compare.ContractRateComparator;
import com.maersk.lcl.models.TestConfig;
import com.maersk.lcl.report.ReportStore;
import com.maersk.lcl.utils.Aliases;

import java.math.BigDecimal;

public class BaseComparatorTest {

    protected void runComparison(
            TestConfig excelCfg,
            String generatedFile,
            String generatedSheet,
            String referenceFile,
            String referenceSheet,
            String outputPrefix,
            int testNumber,
            String testName
    ) throws Exception {

        System.out.println("\n=== Running Comparison: " + testName + " ===");

        ContractRateComparator.CompareConfig cfg = new ContractRateComparator.CompareConfig();

        // File + Sheet setup
        cfg.generatedPath = generatedFile;
        cfg.generatedSheet = generatedSheet;

        cfg.referencePath = referenceFile;
        cfg.referenceSheet = referenceSheet;

        // KEY & COMPARE COLUMNS from Excel DataProvider
        cfg.withKeyColumns(excelCfg.KEY_COLS)
                .withCompareColumns(excelCfg.COMPARE_COLUMNS)
                .withNumericColumns(excelCfg.COMPARE_COLUMNS);

        // Alias normalization enabled
        cfg.aliases = Aliases.defaultAliasMap();

        // Numeric tolerance
        cfg.numericTolerance = new BigDecimal("0.01");

        // Output settings
        cfg.writeCsv = true;
        cfg.writeHtml = true;
        cfg.outputDir = com.maersk.lcl.utils.LCLConstants.OUTPUT_DIR;
        cfg.outputPrefix = outputPrefix;

        // Run comparison
        ContractRateComparator.ComparisonResult result =
                ContractRateComparator.compare(cfg);

        // Store in ReportStore for Summary output
        ReportStore.add(testNumber, testName, outputPrefix, result);

        // Assertions
        ComparisonAsserts.assertNoDifferences(result);
        ComparisonAsserts.assertNoMissingOnEitherSide(result);
    }
}