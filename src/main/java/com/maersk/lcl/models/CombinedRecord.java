package com.maersk.lcl.models;

import java.util.LinkedHashMap;
import java.util.List;

public class CombinedRecord {
    public final ChargeSection section;                 // OCEAN/ORIGIN/DESTINATION
    public final List<String> pricingRow;               // aligned with pricingHeaders order
    public final LinkedHashMap<String, String> chargeMap; // header -> value

    public CombinedRecord(ChargeSection section, List<String> pricingRow, LinkedHashMap<String, String> chargeMap) {
        this.section = section;
        this.pricingRow = pricingRow;
        this.chargeMap  = chargeMap;
    }
}