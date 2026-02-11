package com.maersk.lcl.compare;

import org.testng.Assert;

public class ComparisonAsserts {

    public static void assertNoDifferences(ContractRateComparator.ComparisonResult r) {
        Assert.assertTrue(r.differences.isEmpty(),
                "Found column differences: " + r.differences.size());
    }

    public static void assertNoMissingOnEitherSide(ContractRateComparator.ComparisonResult r) {
        Assert.assertTrue(r.onlyInGeneratedKeys.isEmpty(),
                "Missing in Reference: " + r.onlyInGeneratedKeys.size());
        Assert.assertTrue(r.onlyInReferenceKeys.isEmpty(),
                "Missing in Generated: " + r.onlyInReferenceKeys.size());
    }

    public static void assertNoDuplicates(ContractRateComparator.ComparisonResult r) {
        Assert.assertTrue(r.duplicatesInGenerated.isEmpty(),
                "Duplicates in Generated: " + r.duplicatesInGenerated.size());
        Assert.assertTrue(r.duplicatesInReference.isEmpty(),
                "Duplicates in Reference: " + r.duplicatesInReference.size());
    }
}