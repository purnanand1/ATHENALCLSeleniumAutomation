
package com.maersk.lcl.compare;

import com.maersk.lcl.compare.ContractRateComparator;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashSet;

public class PricingCompareBase {

    protected ContractRateComparator.CompareConfig baseConfig(
            String generated, String genSheet,
            String reference, String refSheet
    ) {
        ContractRateComparator.CompareConfig cfg = new ContractRateComparator.CompareConfig();
        cfg.generatedPath = generated;
        cfg.generatedSheet = genSheet;

        cfg.referencePath = reference;
        cfg.referenceSheet = refSheet;

        // default numeric column
        cfg.numericColumns = new HashSet<>(Arrays.asList("price"));
        cfg.numericTolerance = new BigDecimal("0.01");

        // optional: output reports
        cfg.outputDir = "./output";
        cfg.writeCsv = true;
        cfg.writeHtml = true;

        return cfg;
    }
}
