package com.maersk.lcl.utils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class Aliases {

    public static final Map<String, List<String>> ALIASES = new HashMap<>();
    public static final Map<String, String> REVERSE = new HashMap<>();

    static {
        // ------------------------
        // PRIMARY IDENTIFIER FIELDS
        // ------------------------

        ALIASES.put("service type", Arrays.asList("Service Type"));
        ALIASES.put("service level", Arrays.asList("Service Level"));
        ALIASES.put("equipment type", Arrays.asList("Equipment Type"));

        ALIASES.put("laneid", Arrays.asList("LaneID", "Lane ID"));

        ALIASES.put("origin cfs", Arrays.asList("Origin CFS", "Origin & Destination"));   // GEN merges Origin+Destination
        ALIASES.put("destination cfs", Arrays.asList("Destination CFS"));                 // GEN does NOT provide separate header

        ALIASES.put("commodity type", Arrays.asList("Commodity Type"));

        ALIASES.put("isheavyweight", Arrays.asList("isHeavyWeight", "Heavy Weight"));
        ALIASES.put("isoversize", Arrays.asList("isOverSize", "OverSize"));
        ALIASES.put("ispalletstackingallowed",
                Arrays.asList("isPalletStackingAllowed", "Pallet Stacking Allowed"));

        ALIASES.put("imo classification code", Arrays.asList("IMO Classification Code"));

        // ------------------------
        // CHARGE META / ATTRIBUTES
        // ------------------------

        ALIASES.put("customized charge name", Arrays.asList("Customized Charge Name"));
        ALIASES.put("charge material code", Arrays.asList("Charge Material Code"));

        ALIASES.put("percentagebasis", Arrays.asList("PercentageBasis", "Percentage Basis"));
        ALIASES.put("conversion ratio", Arrays.asList("Conversion Ratio"));
        ALIASES.put("unit factor", Arrays.asList("Unit Factor"));

        // ------------------------
        // PRICE FIELDS
        // ------------------------
        ALIASES.put("price", Arrays.asList("Price"));
        ALIASES.put("minimum price", Arrays.asList("Minimum Price"));
        ALIASES.put("maximum price", Arrays.asList("Maximum Price"));

        // ------------------------
        // CURRENCY + CHARGE BASIS
        // ------------------------
        ALIASES.put("charge currency", Arrays.asList("Charge Currency", "Currency"));

        ALIASES.put("charge basis", Arrays.asList("Charge Basis"));

        // ------------------------
        // CALCULATION / LOGIC FIELDS
        // ------------------------
        ALIASES.put("calculation method",
                Arrays.asList("Calculation Method"));

        ALIASES.put("calculator unit",
                Arrays.asList("Calculator Unit"));

        ALIASES.put("charge type",
                Arrays.asList("Charge type", "Charge Type"));

        ALIASES.put("included charges",
                Arrays.asList("Included Charges"));

        // ------------------------
        // VALIDITY DATES
        // ------------------------
        ALIASES.put("validity start date",
                Arrays.asList("Validity Start Date", "Valid start Date"));

        ALIASES.put("validity end date",
                Arrays.asList("Validity End Date"));

        // ------------------------
        // EXPRESSIONS
        // ------------------------
        ALIASES.put("expressions",
                Arrays.asList("Expressions", "Expression"));


        // Transport / Service Provider
        ALIASES.put("transport provider",
                Arrays.asList("Transport Provider", "Service Provider"));

// Planned Load
        ALIASES.put("planned load",
                Arrays.asList("Planned Load"));

// Via
        ALIASES.put("via",
                Arrays.asList("Via"));

// Planned Discharge
        ALIASES.put("planned discharge",
                Arrays.asList("Planned Discharge"));

// Included Charges - Freight
        ALIASES.put("included charges - freight",
                Arrays.asList("Included Charges - Freight", "Freight Included Charges"));

// Included Charges - Origin
        ALIASES.put("included charges - origin",
                Arrays.asList("Included Charges - Origin", "Origin Included Charges"));

// Included Charges - Destination
        ALIASES.put("included charges - destination",
                Arrays.asList("Included Charges - Destination", "Destination Included Charges"));


        // ===== SOURCE (only in generated) =====


        ALIASES.put("source", Arrays.asList(
                "Source"));

        String COMBINED_OD_CANON = "origin+destination cfs";

        ALIASES.put(COMBINED_OD_CANON, Arrays.asList(
                "Origin & Destination",      // FIXED (no &amp;)
                "Origin and Destination",
                "origin destination cfs",
                "origin cfs - destination cfs",
                "origin/destination cfs",
                "o/d cfs"
        ));






                // ------------------------
        // BUILD REVERSE LOOKUP
        // ------------------------
        for (Map.Entry<String, List<String>> entry : ALIASES.entrySet()) {
            String canonical = entry.getKey();
            for (String variant : entry.getValue()) {
                REVERSE.put(variant.trim().toLowerCase(), canonical);
            }
            REVERSE.put(canonical.trim().toLowerCase(), canonical);
        }
    }

    // ------------------------
    // Header normalizer
    // ------------------------
    public static String normalize(String header) {
        if (header == null) return null;
        String key = header.trim().toLowerCase();
        return REVERSE.getOrDefault(key, header); // if unknown, return original
    }

    public static Map<String, String> defaultAliasMap() {
        // Return a copy so callers can't mutate our static REVERSE
        return new HashMap<String, String>(REVERSE);
    }




// Aliases.java

// imports you need:
// import java.text.ParseException;
// import java.text.SimpleDateFormat;
// import java.util.Arrays;
// import java.util.Date;
// import java.util.List;
// import java.util.Locale;
// import java.util.Map;

    public static String normalizeDate(String input) {
        if (input == null) return "";
        String v = input.trim();
        if (v.isEmpty()) return "";

        // Clean-ups
        v = v.replace('\u00A0', ' ')         // non-breaking space
                .replace(",", "")               // drop commas
                .replaceAll("\\s+", " ")        // collapse spaces
                .trim();

        // Fast path: already ISO yyyy-MM-dd
        if (v.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return v;
        }

        // 1) Unambiguous patterns first (month names, ISO-ish, compact)
        List<SimpleDateFormat> unambiguous = Arrays.asList(
                sdf("dd-MMM-yyyy"),  // 01-Jun-2028
                sdf("d-MMM-yyyy"),
                sdf("dd/MMM/yyyy"),  // 01/Jun/2028
                sdf("d/MMM/yyyy"),
                sdf("dd MMM yyyy"),  // 01 Jun 2028
                sdf("d MMM yyyy"),
                sdf("dd MMMM yyyy"), // 01 June 2028
                sdf("d MMMM yyyy"),
                sdf("yyyy/MM/dd"),   // 2028/06/01
                sdf("yyyy.M.d"),     // 2028.6.1
                sdf("yyyy.MM.dd"),   // 2028.06.01
                sdf("yyyyMMdd")      // 20280601
        );
        Date parsed = tryParseAny(v, unambiguous);
        if (parsed != null) return iso(parsed);

        // 2) Numeric day-month-year first (preferred: DMY)
        List<SimpleDateFormat> dmy = Arrays.asList(
                sdf("dd/MM/yyyy"),
                sdf("d/M/yyyy"),
                sdf("dd-MM-yyyy"),
                sdf("d-M-yyyy"),
                sdf("dd.MM.yyyy"),
                sdf("d.M.yyyy")
        );
        parsed = tryParseAny(v, dmy);
        if (parsed != null) return iso(parsed);

        // 3) Numeric month-day-year (fallback only when DMY fails)
        //    This will parse strings like 06/13/2028 (DMY impossible) as MDY.
        List<SimpleDateFormat> mdy = Arrays.asList(
                sdf("MM/dd/yyyy"),
                sdf("M/d/yyyy"),
                sdf("MM-dd-yyyy"),
                sdf("M-d-yyyy"),
                sdf("MM.dd.yyyy"),
                sdf("M.d.yyyy")
        );
        parsed = tryParseAny(v, mdy);
        if (parsed != null) return iso(parsed);

        // Not recognized -> return cleaned original
        return v;
    }

    public static void normalizeDateInPlace(Map<String, String> row, String aliasKey) {
        String key = Aliases.normalize(aliasKey);
        if (!row.containsKey(key)) return;

        String raw = row.get(key);
        if (raw == null || raw.trim().isEmpty()) return;

        row.put(key, normalizeDate(raw));
    }

// ---- helpers ----

    private static SimpleDateFormat sdf(String pattern) {
        SimpleDateFormat f = new SimpleDateFormat(pattern, Locale.ENGLISH);
        f.setLenient(false);
        return f;
    }

    private static Date tryParseAny(String text, List<SimpleDateFormat> patterns) {
        for (SimpleDateFormat f : patterns) {
            try {
                return f.parse(text);
            } catch (ParseException ignore) { }
        }
        return null;
    }

    private static String iso(Date d) {
        SimpleDateFormat out = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
        out.setLenient(false);
        return out.format(d);
    }
}

