import org.apache.poi.openxml4j.exceptions.InvalidFormatException;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Campareclass
 *
 * Compares Price by composite pricing key:
 *   Service Type, Service Level, Equipment Type, LaneID, Origin CFS, Destination CFS,
 *   Commodity Type, isHeavyWeight, isOverSize, isPalletStackingAllowed, IMO Classification Code,
 *   Charge Material Code
 *
 * Supports case where GENERATED sheet has Origin & Destination in ONE combined column
 * (e.g., "Origin CFS - Destination CFS"), while REFERENCE sheet has them in TWO separate columns.
 *
 * Outputs per pair (CSV):
 *  - <prefix>_price_discrepancies.csv
 *  - <prefix>_price_matches.csv
 *  - <prefix>_missing_in_reference.csv
 *  - <prefix>_missing_in_generated.csv
 *  - <prefix>_duplicates_in_generated.csv
 *  - <prefix>_duplicates_in_reference.csv
 *
 * USAGE OPTIONS:
 *  1) Run all three defaults (Ocean, Origin, Destination):
 *      java Campareclass
 *
 *  2) Run ONE pair:
 *      java Campareclass "genFile.xlsx" "GenSheet" "refFile.xlsx" "RefSheet" "C:\\out"
 *
 *  3) Run MULTIPLE pairs (repeat group of 5 args):
 *      java Campareclass gen1 sheet1 ref1 refSheet1 outDir gen2 sheet2 ref2 refSheet2 outDir ...
 */
public class Campareclass {

    // -------------------- DEFAULTS --------------------
    // Ocean
    private static final String DEFAULT_GENERATED_OCEAN_FILE  = "C:\\path\\generated.xlsx";
    private static final String DEFAULT_GENERATED_OCEAN_SHEET = "Ocean_Combined";
    private static final String DEFAULT_REFERENCE_FILE        = "C:\\path\\reference.xlsx";
    private static final String DEFAULT_REFERENCE_OCEAN_SHEET = "Freight";

    // Origin
    private static final String DEFAULT_GENERATED_ORIGIN_FILE  = "C:\\Users\\PTH174\\IdeaProjects\\seleniumtestingframework\\combined_origin.xlsx";
    private static final String DEFAULT_GENERATED_ORIGIN_SHEET = "Origin_Combined";
    private static final String DEFAULT_REFERENCE_ORIGIN_SHEET = "Origin";

    // Destination
    private static final String DEFAULT_GENERATED_DEST_FILE  = "C:\\Users\\PTH174\\IdeaProjects\\seleniumtestingframework\\combined_destination.xlsx";
    private static final String DEFAULT_GENERATED_DEST_SHEET = "Destination_Combined";
    private static final String DEFAULT_REFERENCE_DEST_SHEET = "destination"; // per your note (lowercase)

    private static final String DEFAULT_OUTPUT_DIR = "C:\\path\\";
    // --------------------------------------------------

    /** Composite KEY columns (ordering defines the key). */
    private static final List<String> KEY_COLUMNS = Arrays.asList(
            "service type",
            "service level",
            "equipment type",
            "laneid",
            "origin cfs",
            "destination cfs",
            "commodity type",
            "isheavyweight",
            "isoversize",
            "ispalletstackingallowed",
            "imo classification code",
            "charge material code"
    );

    /** Only compare PRICE per your requirement. */
    private static final List<String> REQUIRED_COMPARE_COLUMNS = Arrays.asList("price");

    /** Pseudo-canonical for combined Origin+Destination column (generated side). */
    private static final String COMBINED_OD_CANON = "origin+destination cfs";

    /** Internal column to store 1-based Excel row number. */
    private static final String ROW_INDEX_COL = "__row_index";

    /** EPSILON for numeric Price comparison (e.g., 0.01 for cents). */
    private static final BigDecimal PRICE_TOLERANCE = new BigDecimal("0.01");

    /** Columns considered boolean-like; normalized to Y/N for key stability. */
    private static final Set<String> BOOLEAN_KEY_COLUMNS = new HashSet<>(Arrays.asList(
            "isheavyweight", "isoversize", "ispalletstackingallowed"
    ));

    /**
     * Aliases to resolve headers to canonical names.
     * We normalize to lowercase, remove punctuation, collapse spaces.
     */
    private static final Map<String, List<String>> ALIASES_GENERATED = new HashMap<>();
    private static final Map<String, List<String>> ALIASES_REFERENCE = new HashMap<>();
    static {
        // ---- Generated (Combined sheets produced by your scraper) ----
        ALIASES_GENERATED.put("service type", Arrays.asList("Service Type"));
        ALIASES_GENERATED.put("service level", Arrays.asList("Service Level"));
        ALIASES_GENERATED.put("equipment type", Arrays.asList("Equipment Type"));
        ALIASES_GENERATED.put("laneid", Arrays.asList("Lane ID"));

        // combined OR separate O/D
        ALIASES_GENERATED.put("origin cfs", Arrays.asList("Origin CFS", "Origin", "Origin CFS Code", "Origin Depot", "origin cfs", "origin"));
        ALIASES_GENERATED.put("destination cfs", Arrays.asList("Destination CFS", "Destination", "Dest CFS", "Destination CFS Code", "destination cfs", "destination"));
        ALIASES_GENERATED.put(COMBINED_OD_CANON, Arrays.asList("Origin & Destination", "Origin and Destination"));

        ALIASES_GENERATED.put("commodity type", Arrays.asList("Commodity Type"));
        ALIASES_GENERATED.put("isheavyweight", Arrays.asList("Heavy Weight", "isHeavyWeight"));
        ALIASES_GENERATED.put("isoversize", Arrays.asList("OverSize", "isOverSize"));
        ALIASES_GENERATED.put("ispalletstackingallowed", Arrays.asList("Pallet Stacking Allowed", "isPalletStackingAllowed"));
        ALIASES_GENERATED.put("imo classification code", Arrays.asList("IMO Classification Code", "IMO Code"));
        ALIASES_GENERATED.put("charge material code", Arrays.asList("Charge Material Code", "Charge Code"));
        ALIASES_GENERATED.put("price", Arrays.asList("Price", "price"));

        // ---- Reference (Freight/Origin/destination) ----
        ALIASES_REFERENCE.put("service type", Arrays.asList("Service Type"));
        ALIASES_REFERENCE.put("service level", Arrays.asList("Service Level"));
        ALIASES_REFERENCE.put("equipment type", Arrays.asList("Equipment Type"));
        ALIASES_REFERENCE.put("laneid", Arrays.asList("LaneID", "Lane ID"));

        ALIASES_REFERENCE.put("origin cfs", Arrays.asList("Origin CFS", "Origin", "Origin CFS Code", "Origin Depot"));
        ALIASES_REFERENCE.put("destination cfs", Arrays.asList("Destination CFS", "Destination", "Dest CFS", "Destination CFS Code"));
        // Rare but safe:
        ALIASES_REFERENCE.put(COMBINED_OD_CANON, Arrays.asList(
                "Origin & Destination", "origin destination cfs", "origin-destination cfs",
                "origin to destination cfs", "origin cfs - destination cfs", "origin/destination cfs", "o/d cfs"
        ));

        ALIASES_REFERENCE.put("commodity type", Arrays.asList("Commodity Type", "Commodity"));
        ALIASES_REFERENCE.put("isheavyweight", Arrays.asList("isHeavyWeight", "Heavy Weight"));
        ALIASES_REFERENCE.put("isoversize", Arrays.asList("isOverSize", "OverSize"));
        ALIASES_REFERENCE.put("ispalletstackingallowed", Arrays.asList("isPalletStackingAllowed", "Pallet Stacking Allowed"));
        ALIASES_REFERENCE.put("imo classification code", Arrays.asList("IMO Classification Code", "IMO Code"));
        ALIASES_REFERENCE.put("charge material code", Arrays.asList("Charge Material Code", "Charge Code"));
        ALIASES_REFERENCE.put("price", Arrays.asList("Price", "price"));
    }

    public static void main(String[] args) {
        try {
            if (args.length == 0) {
                // Run ALL THREE DEFAULTS
                System.out.println("Running defaults for Ocean, Origin, Destination ...");
                comparePair(
                        DEFAULT_GENERATED_OCEAN_FILE, DEFAULT_GENERATED_OCEAN_SHEET,
                        DEFAULT_REFERENCE_FILE,       DEFAULT_REFERENCE_OCEAN_SHEET,
                        DEFAULT_OUTPUT_DIR,
                        "ocean"
                );
                comparePair(
                        DEFAULT_GENERATED_ORIGIN_FILE, DEFAULT_GENERATED_ORIGIN_SHEET,
                        DEFAULT_REFERENCE_FILE,        DEFAULT_REFERENCE_ORIGIN_SHEET,
                        DEFAULT_OUTPUT_DIR,
                        "origin"
                );
                comparePair(
                        DEFAULT_GENERATED_DEST_FILE, DEFAULT_GENERATED_DEST_SHEET,
                        DEFAULT_REFERENCE_FILE,      DEFAULT_REFERENCE_DEST_SHEET,
                        DEFAULT_OUTPUT_DIR,
                        "destination"
                );
            } else if (args.length % 5 == 0) {
                // Run MULTIPLE PAIRS (each group of 5 args)
                for (int i = 0; i < args.length; i += 5) {
                    String genFile  = args[i];
                    String genSheet = args[i+1];
                    String refFile  = args[i+2];
                    String refSheet = args[i+3];
                    String outDir   = args[i+4];
                    String prefix   = safePrefix(genSheet);

                    System.out.printf("Running pair: %s [%s] vs %s [%s]%n",
                            genFile, genSheet, refFile, refSheet);

                    comparePair(genFile, genSheet, refFile, refSheet, outDir, prefix);
                }
            } else {
                System.err.println("Invalid arguments. Provide none (to run defaults) or groups of 5:");
                System.err.println("  genFile genSheet refFile refSheet outDir  [repeat as needed]");
                System.exit(2);
            }
        } catch (Exception e) {
            System.err.println("ERROR: " + e.getMessage());
            e.printStackTrace();
            System.exit(2);
        }
    }

    /** Generate a safe filename prefix from sheet (lowercase, alnum+underscore only). */
    private static String safePrefix(String sheet) {
        if (sheet == null || sheet.trim().isEmpty()) return "compare";
        String s = sheet.trim().toLowerCase(Locale.ROOT);
        s = s.replaceAll("[^a-z0-9]+", "_");
        s = s.replaceAll("_+", "_");
        return s;
    }

    /** Top-level function that performs one comparison run and writes CSV outputs with given prefix. */
    private static void comparePair(String generatedFile, String generatedSheet,
                                    String referenceFile, String referenceSheet,
                                    String outDir, String prefix) throws IOException {

        // 1) Read & canonicalize both files (focus on extended pricing key + Price)
        List<Map<String,String>> genRows = readCanonicalRows(generatedFile, generatedSheet, ALIASES_GENERATED, true);
        List<Map<String,String>> refRows = readCanonicalRows(referenceFile, referenceSheet, ALIASES_REFERENCE, false);

        // 2) Build key maps and capture duplicates
        DedupeResult genRes = buildKeyMapWithDuplicates(genRows);
        DedupeResult refRes = buildKeyMapWithDuplicates(refRows);

        Map<String, Map<String,String>> genMap = genRes.firstByKey;
        Map<String, Map<String,String>> refMap = refRes.firstByKey;

        // 3) Sets for comparison
        Set<String> genKeys = new TreeSet<>(genMap.keySet());
        Set<String> refKeys = new TreeSet<>(refMap.keySet());

        Set<String> matchedKeys = new TreeSet<>(genKeys);
        matchedKeys.retainAll(refKeys);

        Set<String> onlyInGenerated = new TreeSet<>(genKeys);
        onlyInGenerated.removeAll(refKeys);

        Set<String> onlyInReference = new TreeSet<>(refKeys);
        onlyInReference.removeAll(genKeys);

        // 4) Price comparison for matched keys
        List<PriceDiff> diffs = new ArrayList<>();
        List<PriceDiff> matches = new ArrayList<>();
        for (String key : matchedKeys) {
            Map<String,String> g = genMap.get(key);
            Map<String,String> r = refMap.get(key);

            BigDecimal gPrice = parsePrice(g.getOrDefault("price", ""));
            BigDecimal rPrice = parsePrice(r.getOrDefault("price", ""));

            boolean isClose = bothNullOrClose(gPrice, rPrice, PRICE_TOLERANCE);

            PriceDiff pd = new PriceDiff(
                    key,
                    extractKeySlice(g), // include all key parts for readability
                    gPrice,
                    rPrice,
                    difference(gPrice, rPrice),
                    parseRowIndex(g.get(ROW_INDEX_COL)),
                    parseRowIndex(r.get(ROW_INDEX_COL)),
                    hasPrice(g.get("price")),
                    hasPrice(r.get("price"))
            );

            if (isClose) {
                matches.add(pd);
            } else {
                diffs.add(pd);
            }
        }

        // 5) Write outputs (prefix in filenames)
        Path p1 = Paths.get(outDir, prefix + "_price_discrepancies.csv");
        Path p1b = Paths.get(outDir, prefix + "_price_matches.csv");
        Path p2 = Paths.get(outDir, prefix + "_missing_in_reference.csv");
        Path p3 = Paths.get(outDir, prefix + "_missing_in_generated.csv");
        Path p4 = Paths.get(outDir, prefix + "_duplicates_in_generated.csv");
        Path p5 = Paths.get(outDir, prefix + "_duplicates_in_reference.csv");

        writePriceDiscrepancies(p1, diffs);
        writePriceMatches(p1b, matches);
        writeMissing(p2, "MISSING_IN_REFERENCE", onlyInGenerated, genMap, true);
        writeMissing(p3, "MISSING_IN_GENERATED", onlyInReference, refMap, false);
        writeDuplicates(p4, genRes.duplicates, true);
        writeDuplicates(p5, refRes.duplicates, false);

        // 6) Print summary
        System.out.println("=== Comparison Summary [" + prefix + "] ===");
        System.out.printf("Generated: %s [%s]%n", generatedFile, generatedSheet);
        System.out.printf("Reference: %s [%s]%n", referenceFile, referenceSheet);
        System.out.println();
        System.out.println("Generated keys: " + genMap.size());
        System.out.println("Reference keys: " + refMap.size());
        System.out.println("Matched keys:   " + matchedKeys.size());
        System.out.println("Only Generated: " + onlyInGenerated.size());
        System.out.println("Only Reference: " + onlyInReference.size());
        System.out.println("Gen duplicates: " + genRes.duplicates.size());
        System.out.println("Ref duplicates: " + refRes.duplicates.size());
        System.out.println("\nOutputs:");
        System.out.println(" - " + p1);
        System.out.println(" - " + p1b);
        System.out.println(" - " + p2);
        System.out.println(" - " + p3);
        System.out.println(" - " + p4);
        System.out.println(" - " + p5);
        System.out.println();
    }

    // ======= Reading & Canonicalization =======

    /**
     * Reads a sheet and returns each row as canonical map:
     *   canonicalHeader -> normalized value (only needed headers are loaded),
     *   plus "__row_index" (1-based Excel row number).
     *
     * If allowCombinedOD is true, the reader will accept a single combined Origin+Destination column
     * and split it into "origin cfs" and "destination cfs".
     */
    private static List<Map<String,String>> readCanonicalRows(String path, String sheetName,
                                                              Map<String, List<String>> aliases,
                                                              boolean allowCombinedOD) throws IOException {
        if (path == null || path.trim().isEmpty()) {
            throw new IllegalArgumentException("Input path is empty for sheet '" + sheetName + "'");
        }
        Path p = Paths.get(path);
        if (!Files.exists(p)) {
            throw new FileNotFoundException("File not found: " + path);
        }

        try (InputStream is = Files.newInputStream(p);
             Workbook wb = WorkbookFactory.create(is)) { // supports both .xls and .xlsx

            Sheet sh = wb.getSheet(sheetName);
            if (sh == null) {
                String available = listSheetNames(wb);
                throw new IllegalArgumentException("Sheet not found: '" + sheetName + "'. Available sheets: " + available);
            }

            Iterator<Row> it = sh.iterator();
            if (!it.hasNext()) throw new IllegalArgumentException("Empty sheet: " + sheetName);

            Row header = nextNonBlank(it);
            if (header == null) throw new IllegalArgumentException("No header row in: " + sheetName);

            Map<String, Integer> hIndex = new LinkedHashMap<>();
            DataFormatter fmt = new DataFormatter(Locale.ROOT, true);

            for (Cell c : header) {
                String raw = fmt.formatCellValue(c);
                String norm = normHeader(raw);
                if (!norm.isEmpty() && !hIndex.containsKey(norm)) {
                    hIndex.put(norm, c.getColumnIndex());
                }
            }

            // We need the full pricing key + price (+ combined OD if allowed)
            Set<String> needed = new LinkedHashSet<>();
            needed.addAll(KEY_COLUMNS);
            needed.addAll(REQUIRED_COMPARE_COLUMNS);
            if (allowCombinedOD) {
                needed.add(COMBINED_OD_CANON);
            }

            Map<String, Integer> idx = new HashMap<>();
            Integer combinedIdx = null;
            for (String canon : needed) {
                List<String> prefs = aliases.getOrDefault(canon, Collections.emptyList());
                Integer found = null;
                for (String pAlias : prefs) {
                    Integer i = hIndex.get(normHeader(pAlias));
                    if (i != null) { found = i; break; }
                }
                idx.put(canon, found);
                if (COMBINED_OD_CANON.equals(canon)) {
                    combinedIdx = found;
                }
            }

            // Warn about missing origin/destination if neither separate nor combined is present
            List<String> trulyMissing = new ArrayList<>();
            for (String k : KEY_COLUMNS) {
                Integer found = idx.get(k);
                if (found == null) {
                    if ((k.equals("origin cfs") || k.equals("destination cfs")) && combinedIdx != null) {
                        continue; // will split from combined
                    }
                    trulyMissing.add(k);
                }
            }
            if (trulyMissing.size() == KEY_COLUMNS.size()) {
                throw new IllegalArgumentException(
                        "None of the required key columns were found in sheet '" + sheetName + "'. " +
                                "Expected some of: " + KEY_COLUMNS + " or combined '" + COMBINED_OD_CANON + "'. " +
                                "Found headers: " + hIndex.keySet()
                );
            } else if (!trulyMissing.isEmpty()) {
                System.out.println("[WARN] Some key columns missing in sheet '" + sheetName + "': " + trulyMissing +
                        ". Matching will proceed using available key parts.");
            }

            List<Map<String,String>> out = new ArrayList<>();
            while (it.hasNext()) {
                Row r = it.next();
                if (isBlank(r)) continue;

                Map<String,String> row = new LinkedHashMap<>();
                // Capture available values
                for (String canon : needed) {
                    Integer col = idx.get(canon);
                    String v = "";
                    if (col != null) {
                        Cell c = r.getCell(col, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
                        v = fmt.formatCellValue(c).trim();
                    }
                    row.put(canon, v);
                }

                // If combined O/D present, split into origin/destination when not separately provided
                if (allowCombinedOD && combinedIdx != null) {
                    String combined = row.getOrDefault(COMBINED_OD_CANON, "");
                    String origin = row.getOrDefault("origin cfs", "");
                    String dest   = row.getOrDefault("destination cfs", "");
                    if ((origin == null || origin.isEmpty()) && (dest == null || dest.isEmpty()) && !combined.isEmpty()) {
                        String[] od = splitOriginDestination(combined);
                        if (od != null && od.length == 2) {
                            origin = od[0];
                            dest   = od[1];
                        }
                    }
                    row.put("origin cfs", origin == null ? "" : origin);
                    row.put("destination cfs", dest == null ? "" : dest);
                }

                // Normalize key parts (uppercase, booleans to Y/N)
                for (String canon : KEY_COLUMNS) {
                    String v = row.getOrDefault(canon, "");
                    v = normalizeKeyValue(canon, v);
                    row.put(canon, v);
                }

                // Store Excel row number (1-based)
                row.put(ROW_INDEX_COL, String.valueOf(r.getRowNum() + 1));

                // Skip rows with fully empty key
                boolean hasAnyKeyPart = false;
                for (String k : KEY_COLUMNS) {
                    String kv = row.getOrDefault(k, "");
                    if (kv != null && !kv.isEmpty()) { hasAnyKeyPart = true; break; }
                }
                if (!hasAnyKeyPart) continue;

                out.add(row);
            }
            return out;

        }
    }

    /** Split a combined Origin/Destination string into [origin, destination]. */
    private static String[] splitOriginDestination(String combined) {
        if (combined == null) return null;
        String s = combined.trim();
        if (s.isEmpty()) return null;

        // Common delimiters
        String[] DELIMS = new String[]{
                " - ", " to ", " -> ", "→", ">", " / ", "/", " | ", "|", " – ", " — ", " - "
        };

        for (String d : DELIMS) {
            int pos = s.indexOf(d);
            if (pos > 0 && pos < s.length() - d.length()) {
                String left = s.substring(0, pos).trim();
                String right = s.substring(pos + d.length()).trim();
                if (!left.isEmpty() && !right.isEmpty()) {
                    return new String[]{ left, right };
                }
            }
        }

        // Fallback: split on 2+ spaces
        String[] tokens = s.split("\\s{2,}");
        if (tokens.length == 2) {
            return new String[]{ tokens[0].trim(), tokens[1].trim() };
        }
        return null;
    }

    /** Normalize individual key value:
     *  - Boolean-like columns -> Y/N
     *  - Others -> uppercase trimmed
     */
    private static String normalizeKeyValue(String canon, String v) {
        if (v == null) v = "";
        String t = v.trim();
        if (BOOLEAN_KEY_COLUMNS.contains(canon)) {
            if (t.isEmpty()) return "";
            String low = t.toLowerCase(Locale.ROOT);
            if (low.equals("y") || low.equals("yes") || low.equals("true") || low.equals("1")) return "Y";
            if (low.equals("n") || low.equals("no") || low.equals("false") || low.equals("0")) return "N";
            return t.toUpperCase(Locale.ROOT); // fallback
        }
        return t.toUpperCase(Locale.ROOT);
    }

    /** Lists sheet names while wb is in scope. */
    private static String listSheetNames(Workbook wb) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < wb.getNumberOfSheets(); i++) {
            if (i > 0) sb.append(", ");
            sb.append('\'').append(wb.getSheetName(i)).append('\'');
        }
        return sb.toString();
    }

    /** Holds first occurrence by key and list of duplicates. */
    private static class DedupeResult {
        Map<String, Map<String,String>> firstByKey = new LinkedHashMap<>();
        List<Map<String,String>> duplicates = new ArrayList<>();
    }

    /** Build key -> first row; capture any duplicates. */
    private static DedupeResult buildKeyMapWithDuplicates(List<Map<String,String>> rows) {
        DedupeResult res = new DedupeResult();
        for (Map<String,String> row : rows) {
            String key = buildKey(row, KEY_COLUMNS);
            if (key.isEmpty()) continue;
            if (res.firstByKey.containsKey(key)) {
                res.duplicates.add(row);
            } else {
                res.firstByKey.put(key, row);
            }
        }
        return res;
    }

    /** Build pipe-joined key with fixed column order (no trailing pipe). */
    private static String buildKey(Map<String,String> row, List<String> orderedColumns) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < orderedColumns.size(); i++) {
            String h = orderedColumns.get(i);
            String v = row.getOrDefault(h, "");
            if (v == null) v = "";
            sb.append(v);
            if (i < orderedColumns.size() - 1) sb.append('|');
        }
        return sb.toString();
    }

    /** For readability in CSV: include all key parts as a single field. */
    private static String extractKeySlice(Map<String,String> row) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < KEY_COLUMNS.size(); i++) {
            String k = KEY_COLUMNS.get(i);
            String v = row.getOrDefault(k, "");
            sb.append(k).append('=').append(csvEscape(v));
            if (i < KEY_COLUMNS.size() - 1) sb.append(';');
        }
        return sb.toString();
    }

    // ======= Comparison helpers (Price) =======

    private static final Pattern NUMERIC_IN_TEXT = Pattern.compile("[-+]?[0-9]*\\.?[0-9]+");

    /** Extracts the first decimal number from the string and makes BigDecimal; returns null if none. */
    private static BigDecimal parsePrice(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty()) return null;

        try {
            return new BigDecimal(t.replaceAll(",", ""));
        } catch (Exception ignore) {}

        Matcher m = NUMERIC_IN_TEXT.matcher(t.replaceAll(",", ""));
        if (m.find()) {
            try {
                return new BigDecimal(m.group());
            } catch (Exception ignore) {}
        }
        return null;
    }

    private static boolean bothNullOrClose(BigDecimal a, BigDecimal b, BigDecimal tol) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        BigDecimal diff = a.subtract(b).abs();
        return diff.compareTo(tol) <= 0;
    }

    private static BigDecimal difference(BigDecimal a, BigDecimal b) {
        if (a == null && b == null) return BigDecimal.ZERO;
        if (a == null) return b.negate();
        if (b == null) return a;
        return a.subtract(b);
    }

    private static boolean hasPrice(String s) {
        return s != null && !s.trim().isEmpty();
    }

    private static int parseRowIndex(String s) {
        try {
            return (s == null || s.isEmpty()) ? -1 : Integer.parseInt(s);
        } catch (Exception e) {
            return -1;
        }
    }

    // ======= Output writers =======

    private static class PriceDiff {
        String key;            // pipe-joined key
        String keySlice;       // readable key expansion (k=v;...)
        BigDecimal genPrice;
        BigDecimal refPrice;
        BigDecimal delta;
        int genRowIndex; // 1-based row index in generated sheet
        int refRowIndex; // 1-based row index in reference sheet
        boolean genHasPrice;
        boolean refHasPrice;
        PriceDiff(String key, String keySlice,
                  BigDecimal genPrice, BigDecimal refPrice, BigDecimal delta,
                  int genRowIndex, int refRowIndex,
                  boolean genHasPrice, boolean refHasPrice) {
            this.key = key;
            this.keySlice = keySlice;
            this.genPrice = genPrice;
            this.refPrice = refPrice;
            this.delta = delta;
            this.genRowIndex = genRowIndex;
            this.refRowIndex = refRowIndex;
            this.genHasPrice = genHasPrice;
            this.refHasPrice = refHasPrice;
        }
    }

    private static void writePriceDiscrepancies(Path out, List<PriceDiff> diffs) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(out, StandardCharsets.UTF_8)) {
            w.write("Key,Key Parts,Generated Price,Reference Price,Delta,Generated Row#,Reference Row#,Gen Has Price,Ref Has Price");
            w.newLine();
            for (PriceDiff d : diffs) {
                w.write(csvJoin(new String[]{
                        d.key,
                        d.keySlice,
                        d.genPrice == null ? "" : d.genPrice.toPlainString(),
                        d.refPrice == null ? "" : d.refPrice.toPlainString(),
                        d.delta == null ? "" : d.delta.toPlainString(),
                        d.genRowIndex <= 0 ? "" : String.valueOf(d.genRowIndex),
                        d.refRowIndex <= 0 ? "" : String.valueOf(d.refRowIndex),
                        d.genHasPrice ? "Y" : "N",
                        d.refHasPrice ? "Y" : "N"
                }));
                w.newLine();
            }
        }
    }

    private static void writePriceMatches(Path out, List<PriceDiff> matches) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(out, StandardCharsets.UTF_8)) {
            w.write("Key,Key Parts,Generated Price,Reference Price,Delta,Generated Row#,Reference Row#,Gen Has Price,Ref Has Price");
            w.newLine();
            for (PriceDiff d : matches) {
                w.write(csvJoin(new String[]{
                        d.key,
                        d.keySlice,
                        d.genPrice == null ? "" : d.genPrice.toPlainString(),
                        d.refPrice == null ? "" : d.refPrice.toPlainString(),
                        d.delta == null ? "" : d.delta.toPlainString(),
                        d.genRowIndex <= 0 ? "" : String.valueOf(d.genRowIndex),
                        d.refRowIndex <= 0 ? "" : String.valueOf(d.refRowIndex),
                        d.genHasPrice ? "Y" : "N",
                        d.refHasPrice ? "Y" : "N"
                }));
                w.newLine();
            }
        }
    }

    private static void writeMissing(Path out, String status,
                                     Set<String> keys,
                                     Map<String, Map<String,String>> sourceMap,
                                     boolean isGeneratedSource) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(out, StandardCharsets.UTF_8)) {
            w.write("Status,Key,Key Parts,Price," +
                    (isGeneratedSource ? "Generated Row#" : "Reference Row#"));
            w.newLine();
            for (String key : keys) {
                Map<String,String> r = sourceMap.getOrDefault(key, Collections.emptyMap());
                String price = r.getOrDefault("price", "");
                String rowNum = r.getOrDefault(ROW_INDEX_COL, "");
                w.write(csvJoin(new String[]{
                        status,
                        key,
                        extractKeySlice(r),
                        price,
                        rowNum
                }));
                w.newLine();
            }
        }
    }

    private static void writeDuplicates(Path out, List<Map<String,String>> dups, boolean isGeneratedSource) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(out, StandardCharsets.UTF_8)) {
            w.write("Key,Key Parts,Price," +
                    (isGeneratedSource ? "Generated Row#" : "Reference Row#"));
            w.newLine();
            for (Map<String,String> r : dups) {
                String key = buildKey(r, KEY_COLUMNS);
                w.write(csvJoin(new String[]{
                        key,
                        extractKeySlice(r),
                        r.getOrDefault("price",""),
                        r.getOrDefault(ROW_INDEX_COL, "")
                }));
                w.newLine();
            }
        }
    }

    // ======= Small utils =======

    private static Row nextNonBlank(Iterator<Row> it) {
        while (it.hasNext()) {
            Row r = it.next();
            if (!isBlank(r)) return r;
        }
        return null;
    }

    private static boolean isBlank(Row r) {
        if (r == null) return true;
        for (int i = r.getFirstCellNum(); i < r.getLastCellNum(); i++) {
            Cell c = r.getCell(i, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
            if (c != null) {
                DataFormatter f = new DataFormatter(Locale.ROOT, true);
                String val = f.formatCellValue(c);
                if (val != null && !val.trim().isEmpty()) return false;
            }
        }
        return true;
    }

    private static String normHeader(String s) {
        if (s == null) return "";
        String t = s.toLowerCase(Locale.ROOT).trim();
        t = t.replace('&', ' ');
        t = t.replace('\u2013','-').replace('\u2014','-'); // en/em dash
        t = t.replaceAll("\\s+", " ");
        t = t.replaceAll("[^a-z0-9]+", " ").trim().replaceAll("\\s+", " ");
        return t;
    }

    private static String csvJoin(String[] arr) {
        StringBuilder sb = new StringBuilder();
        for (int i=0;i<arr.length;i++) {
            if (i > 0) sb.append(',');
            sb.append(csvEscape(arr[i]));
        }
        return sb.toString();
    }

    private static String csvEscape(String s) {
        if (s == null) return "";
        boolean need = s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r") || s.contains(";");
        if (!need) return s;
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}