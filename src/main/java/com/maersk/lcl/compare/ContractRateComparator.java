package com.maersk.lcl.compare;
import com.maersk.lcl.utils.Aliases;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


import static com.maersk.lcl.utils.Aliases.normalizeDate;

/**
 * ContractRateComparator
 *
 * Compares ONLY "Contracted" rows from the GENERATED file (filtered by "Source" column),
 * against the REFERENCE file (which already contains only contracted rates).
 *
 * - Clean, simplified logic
 * - Configurable key columns and compare columns
 * - Numeric tolerance (e.g., for Price)
 * - Optional CSV/HTML outputs
 * - Returns ComparisonResult for TestNG assertions
 */
public class ContractRateComparator {
    // ======== Public API ========
    public static ComparisonResult compare(CompareConfig cfg) throws IOException {
        Objects.requireNonNull(cfg, "CompareConfig must not be null");
        validateConfig(cfg);
        // 1) Load and filter rows
        List<Map<String, String>> genRows = readCanonicalRows(
                cfg.generatedPath, cfg.generatedSheet, true /*allowCombinedOD*/, true /*filterContractOnly*/
        );
        List<Map<String, String>> refRows = readCanonicalRows(
                cfg.referencePath, cfg.referenceSheet, true /*allowCombinedOD*/, false /*filterContractOnly*/
        );
        // 2) Build key maps + capture duplicates
        DedupeResult genRes = buildKeyMapWithDuplicates(genRows, cfg.keyColumns);
        DedupeResult refRes = buildKeyMapWithDuplicates(refRows, cfg.keyColumns);
        Map<String, Map<String, String>> genMap = genRes.firstByKey;
        Map<String, Map<String, String>> refMap = refRes.firstByKey;
        // 3) Key sets
        Set<String> genKeys = new TreeSet<>(genMap.keySet());
        Set<String> refKeys = new TreeSet<>(refMap.keySet());
        Set<String> matchedKeys = new TreeSet<>(genKeys);
        matchedKeys.retainAll(refKeys);
        Set<String> onlyInGenerated = new TreeSet<>(genKeys);
        onlyInGenerated.removeAll(refKeys);
        Set<String> onlyInReference = new TreeSet<>(refKeys);
        onlyInReference.removeAll(genKeys);
        // 4) Column-wise comparison
        List<ColumnDiff> diffs = new ArrayList<>();
        List<ColumnDiff> matches = new ArrayList<>();
        for (String key : matchedKeys) {
            Map<String, String> g = genMap.get(key);
            Map<String, String> r = refMap.get(key);
            ColumnDiff cd = compareColumnsForKey(
                    key, cfg.keyColumns, cfg.compareColumns, g, r, cfg.numericColumns, cfg.numericTolerance
            );
            if (cd.hasAnyDifference()) diffs.add(cd); else matches.add(cd);
        }
        // 5) Build result
        ComparisonResult result = new ComparisonResult();
        result.config = cfg;
        result.generatedRowCount = genRows.size();
        result.referenceRowCount = refRows.size();
        result.generatedUniqueKeys = genMap.size();
        result.referenceUniqueKeys = refMap.size();
        result.matchedKeys = matchedKeys.size();
        result.onlyInGeneratedKeys = toDetailedMissing(onlyInGenerated, genMap, cfg.keyColumns, cfg.compareColumns);
        result.onlyInReferenceKeys = toDetailedMissing(onlyInReference, refMap, cfg.keyColumns, cfg.compareColumns);
        result.duplicatesInGenerated = genRes.duplicates;
        result.duplicatesInReference = refRes.duplicates;
        result.differences = diffs;
        result.matches = matches;
        // 6) Optional outputs
        if (cfg.writeCsv || cfg.writeHtml) {
            String prefix = cfg.outputPrefix != null ? cfg.outputPrefix : safePrefix(cfg.generatedSheet);
            Path outDir = Paths.get(cfg.outputDir != null ? cfg.outputDir : ".");
            Files.createDirectories(outDir);
            if (cfg.writeCsv) writeCsvOutputs(outDir, prefix, result);
            if (cfg.writeHtml) writeHtmlOutputs(outDir, prefix, result);
        }
        // 7) Console summary
        printSummary(result);
        return result;
    }
    // ======== Configuration & Result ========
    public static class CompareConfig {
        public String generatedPath;
        public String generatedSheet;
        public String referencePath;
        public String referenceSheet;

        public List<String> keyColumns;
        public List<String> compareColumns;
        public Set<String> numericColumns = new HashSet<>(Collections.singletonList("price"));

        public BigDecimal numericTolerance = new BigDecimal("0.01");

        public boolean writeCsv = false;
        public boolean writeHtml = false;
        public String outputDir;
        public String outputPrefix;

        public Map<String, String> aliases;

        // FIX #1 — accept List directly
        public CompareConfig withKeyColumns(List<String> cols) {
            this.keyColumns = lowerList(cols);
            return this;
        }

        public CompareConfig withCompareColumns(List<String> cols) {
            this.compareColumns = lowerList(cols);
            return this;
        }

        // FIX #2 — allow varargs as well
        public CompareConfig withCompareColumns(String... cols) {
            this.compareColumns = lowerArray(cols);
            return this;
        }

        public CompareConfig withNumericColumns(List<String> cols) {
            this.numericColumns = new HashSet<>(lowerList(cols));
            return this;
        }

        public CompareConfig withNumericColumns(String... cols) {
            this.numericColumns = new HashSet<>(lowerArray(cols));
            return this;
        }

        private static List<String> lowerList(List<String> list) {
            List<String> out = new ArrayList<>();
            if (list == null) return out;
            for (String s : list) {
                if (s != null) out.add(s.trim().toLowerCase());
            }
            return out;
        }

        private static List<String> lowerArray(String[] arr) {
            List<String> out = new ArrayList<>();
            if (arr == null) return out;
            for (String s : arr) {
                if (s != null) out.add(s.trim().toLowerCase());
            }
            return out;
        }
    }
    public static class ComparisonResult {
        public CompareConfig config;
        public int generatedRowCount;
        public int referenceRowCount;
        public int generatedUniqueKeys;
        public int referenceUniqueKeys;
        public int matchedKeys;
        public List<MissingRecord> onlyInGeneratedKeys; // present in gen, missing in ref
        public List<MissingRecord> onlyInReferenceKeys; // present in ref, missing in gen
        public List<Map<String, String>> duplicatesInGenerated;
        public List<Map<String, String>> duplicatesInReference;
        public List<ColumnDiff> differences;
        public List<ColumnDiff> matches;
    }
    public static class MissingRecord {
        public String key;
        public String keyParts;
        public Map<String,String> row;
    }
    /** Holds per-key differences across multiple columns. */
    public static class ColumnDiff {
        public String key;
        public String keyParts;
        public List<SingleColumnDiff> columnDiffs = new ArrayList<>();
        public boolean hasAnyDifference() {
            for (SingleColumnDiff d : columnDiffs) if (!d.isMatch) return true;
            return false;
        }
    }
    public static class SingleColumnDiff {
        public String column; // canonical name
        public String genValue;
        public String refValue;
        public boolean isNumeric;
        public boolean isMatch;
        public String note; // e.g., "Δ=0.02 > tol 0.01"
        public String Comment;
    }
    // ======== Reading / Canonicalization / Filtering ========
    /** Aliases map for header normalization (both sides). */
    private static final Map<String, List<String>> ALIASES = new HashMap<>();
    private static final String ROW_INDEX_COL = "__row_index";
    private static final String COMBINED_OD_CANON = "origin+destination cfs";
    static {
        // Common keys
        ALIASES.put("service type", Arrays.asList("Service Type"));
        ALIASES.put("service level", Arrays.asList("Service Level"));
        ALIASES.put("equipment type", Arrays.asList("Equipment Type"));
        ALIASES.put("laneid", Arrays.asList("Lane ID","LaneID"));
        // Origin/Destination separate or combined
        ALIASES.put("origin cfs", Arrays.asList("Origin CFS","Origin","Origin CFS Code","Origin Depot"));
        ALIASES.put("destination cfs", Arrays.asList("Destination CFS","Destination","Dest CFS","Destination CFS Code"));
        ALIASES.put(COMBINED_OD_CANON, Arrays.asList("Origin & Destination", "Origin and Destination",
                "origin destination cfs", "origin cfs - destination cfs", "origin/destination cfs", "o/d cfs"));
        // Other key attributes
        ALIASES.put("commodity type", Arrays.asList("Commodity Type","Commodity"));
        ALIASES.put("isheavyweight", Arrays.asList("Heavy Weight","isHeavyWeight"));
        ALIASES.put("isoversize", Arrays.asList("OverSize","isOverSize"));
        ALIASES.put("ispalletstackingallowed", Arrays.asList("Pallet Stacking Allowed","isPalletStackingAllowed"));
        ALIASES.put("imo classification code", Arrays.asList("IMO Classification Code","IMO Code"));
        ALIASES.put("charge material code", Arrays.asList("Charge Material Code","Charge Code"));
        // Compare columns
        ALIASES.put("price", Arrays.asList("Price","price","Rate","Contract Price"));
        ALIASES.put("currency", Arrays.asList("Currency","Charge Currency"));

        ALIASES.put("percentagebasis", Arrays.asList("PercentageBasis", "Percentage Basis"));
        ALIASES.put("conversion ratio", Arrays.asList("Conversion Ratio"));
        ALIASES.put("unit factor", Arrays.asList("Unit Factor"));

        ALIASES.put("calculation method",
                Arrays.asList("Calculation Method"));

        ALIASES.put("calculator unit",
                Arrays.asList("Calculator Unit"));
        ALIASES.put("charge basis", Arrays.asList("Charge Basis"));

        ALIASES.put("charge type",
                Arrays.asList("Charge type", "Charge Type"));
        ALIASES.put("included charges",
                Arrays.asList("Included Charges"));

        // VALIDITY DATES
        // ------------------------
        ALIASES.put("validity start date",
                Arrays.asList("Validity Start Date", "Valid start Date"));

        ALIASES.put("validity end date",
                Arrays.asList("Validity End Date"));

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

        // Generated-only
        ALIASES.put("source", Arrays.asList("Source","Rate Source"));
    }
    private static List<Map<String, String>> readCanonicalRows(
            String path, String sheetName, boolean allowCombinedOD, boolean filterContractOnly
    ) throws IOException {
        if (path == null || path.trim().isEmpty()) {
            throw new IllegalArgumentException("Input path is empty for sheet '" + sheetName + "'");
        }
        Path p = Paths.get(path);
        if (!Files.exists(p)) throw new FileNotFoundException("File not found: " + path);
        try (InputStream is = Files.newInputStream(p);
             Workbook wb = WorkbookFactory.create(is)) {
            Sheet sh = wb.getSheet(sheetName);
            if (sh == null) throw new IllegalArgumentException(
                    "Sheet not found: '" + sheetName + "'. Available: " + listSheetNames(wb)
            );
            Iterator<Row> it = sh.iterator();
            if (!it.hasNext()) return Collections.emptyList();
            Row header = nextNonBlank(it);
            if (header == null) return Collections.emptyList();
            DataFormatter fmt = new DataFormatter(Locale.ROOT, true);
            Map<String, Integer> hIndex = new LinkedHashMap<>();
            for (Cell c : header) {
                String raw = fmt.formatCellValue(c);
                String norm = normHeader(raw);
                if (!norm.isEmpty() && !hIndex.containsKey(norm)) {
                    hIndex.put(norm, c.getColumnIndex());
                }
            }
            // Build reverse alias index (alias norm -> canonical)
            Map<String, String> aliasReverse = new HashMap<>();
            for (Map.Entry<String, List<String>> e : ALIASES.entrySet()) {
                String canon = e.getKey();
                for (String a : e.getValue()) aliasReverse.put(normHeader(a), canon);
            }
            // Map header index -> canonical name (when known)
            Map<Integer, String> colToCanon = new HashMap<>();
            for (Map.Entry<String, Integer> e : hIndex.entrySet()) {
                String aliasNorm = e.getKey();
                Integer colIdx = e.getValue();
                String canon = aliasReverse.get(aliasNorm);
                if (canon != null) colToCanon.put(colIdx, canon);
            }
            List<Map<String, String>> out = new ArrayList<>();
            while (it.hasNext()) {
                Row r = it.next();
                if (isBlank(r)) continue;
                Map<String, String> row = new LinkedHashMap<>();
                // Capture all known canon headers
                for (Map.Entry<Integer, String> e : colToCanon.entrySet()) {
                    int col = e.getKey();
                    String canon = e.getValue();
                    Cell c = r.getCell(col, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
                    String v = fmt.formatCellValue(c).trim();
                    row.put(canon, v);
                }
                // If combined OD present but separate missing, split
                if (allowCombinedOD) {
                    String combined = safe(row.get(COMBINED_OD_CANON));
                    String origin = safe(row.get("origin cfs"));
                    String dest = safe(row.get("destination cfs"));
                    if (isEmpty(origin) && isEmpty(dest) && !isEmpty(combined)) {
                        String[] od = splitOriginDestination(combined);
                        if (od != null && od.length == 2) {
                            row.put("origin cfs", od[0]);
                            row.put("destination cfs", od[1]);
                        }
                    }
                }
                // Normalize known key-like fields (case-insensitive compare stability)

// PRIMARY IDENTIFIER FIELDS
                normalizeKeyValueInPlace(row, "service type");
                normalizeKeyValueInPlace(row, "service level");
                normalizeKeyValueInPlace(row, "equipment type");
                normalizeKeyValueInPlace(row, "laneid");
                normalizeKeyValueInPlace(row, "origin cfs");
                normalizeKeyValueInPlace(row, "destination cfs");
                normalizeKeyValueInPlace(row, "commodity type");

                normalizeBooleanYNInPlace(row, "isheavyweight");
                normalizeBooleanYNInPlace(row, "isoversize");
                normalizeBooleanYNInPlace(row, "ispalletstackingallowed");

                normalizeKeyValueInPlace(row, "imo classification code");

// CHARGE META / ATTRIBUTES
                normalizeKeyValueInPlace(row, "customized charge name");
                normalizeKeyValueInPlace(row, "charge material code");

                normalizeKeyValueInPlace(row, "percentagebasis");
                normalizeKeyValueInPlace(row, "conversion ratio");
                normalizeKeyValueInPlace(row, "unit factor");

// PRICE
                normalizeKeyValueInPlace(row, "price");
                normalizeKeyValueInPlace(row, "minimum price");
                normalizeKeyValueInPlace(row, "maximum price");

// CURRENCY + BASIS
                normalizeKeyValueInPlace(row, "currency");
                normalizeKeyValueInPlace(row, "charge basis");

// CALCULATION FIELDS
                normalizeKeyValueInPlace(row, "calculation method");
                normalizeKeyValueInPlace(row, "calculator unit");
                normalizeKeyValueInPlace(row, "charge type");
                normalizeKeyValueInPlace(row, "included charges");


// EXPRESSIONS
                normalizeKeyValueInPlace(row, "expressions");


                Aliases.normalizeDateInPlace(row, "validity start date");
                Aliases.normalizeDateInPlace(row, "validity end date");

               // New hederas added

                normalizeKeyValueInPlace(row, "transport provider");
                normalizeKeyValueInPlace(row, "planned load");
                normalizeKeyValueInPlace(row, "via");
                normalizeKeyValueInPlace(row, "planned discharge");
                normalizeKeyValueInPlace(row, "included charges - freight");
                normalizeKeyValueInPlace(row, "included charges - origin");
                normalizeKeyValueInPlace(row, "included charges - destination");







                // Store 1-based row number
                row.put(ROW_INDEX_COL, String.valueOf(r.getRowNum() + 1));

                // >>> INSERTED GUARDS: skip repeated header rows and empty-key rows
                if (looksLikeRepeatedHeader(row, colToCanon.values())) continue;
                if (allKeyColumnsEmpty(row, Arrays.asList(
                        "service type", "service level", "equipment type",
                        "origin cfs", "destination cfs", "laneid", "commodity type"
                ))) continue;

                // Filter: only Contracted from generated side (when Source exists)
                if (filterContractOnly) {
                    String src = row.getOrDefault("source", "");
                    if (!isContractSource(src)) continue;
                }
                out.add(row);
            }
            return out;
        }
    }




    private static boolean isContractSource(String src) {
        if (src == null) return false;
        String t = src.trim().toUpperCase(Locale.ROOT);
        // Accept common tokens for contracted rates captured by your app
        return t.contains("CONTRACT"); // matches "CONTRACT", "CONTRACTED", "CONTRACT RATE", etc.
    }
    // ======== Comparison ========
    private static class DedupeResult {
        Map<String, Map<String,String>> firstByKey = new LinkedHashMap<>();
        List<Map<String,String>> duplicates = new ArrayList<>();
    }
    private static DedupeResult buildKeyMapWithDuplicates(List<Map<String,String>> rows, List<String> orderedKeyColumns) {
        DedupeResult res = new DedupeResult();
        if (rows == null) return res;
        for (Map<String,String> row : rows) {
            String key = buildKey(row, orderedKeyColumns);
            if (key.isEmpty()) continue;
            if (res.firstByKey.containsKey(key)) res.duplicates.add(row);
            else res.firstByKey.put(key, row);
        }
        return res;
    }
    // --- In ContractRateComparator.java ---

    // helpers (place anywhere inside the class)
    private static boolean looksLikeDateColumn(String col) {
        if (col == null) return false;
        String c = col.toLowerCase(Locale.ROOT).trim();
        // Matches your headers like "validity start date", "validity end date", or any "...date"
        return c.contains("date") || c.contains("validity");
    }

    private static boolean looksLikeDateValue(String s) {
        if (s == null) return false;
        String t = s.trim();
        if (t.isEmpty()) return false;
        // yyyy-MM-dd, yyyy/MM/dd, yyyy.MM.dd
        if (t.matches("\\b\\d{4}[-/.]\\d{1,2}[-/.]\\d{1,2}\\b")) return true;
        // dd/MM/yyyy or dd-MM-yyyy or dd.MM.yyyy
        if (t.matches("\\b\\d{1,2}[-/.]\\d{1,2}[-/.]\\d{4}\\b")) return true;
        // 01-Jun-2028, 1 Jun 2028, 1 June 2028
        if (t.matches("\\b\\d{1,2}[-/ ]?[A-Za-z]{3,}[-/ ]?\\d{4}\\b")) return true;
        return false;
    }

    // drop-in replacement
    private static ColumnDiff compareColumnsForKey(
            String key,
            List<String> keyColumns,
            List<String> compareColumns,
            Map<String, String> gen,
            Map<String, String> ref,
            Set<String> numericColumns,
            BigDecimal tol
    ) {
        ColumnDiff cd = new ColumnDiff();
        cd.key = key;
        cd.keyParts = extractKeySlice(gen, keyColumns);

        for (String col : compareColumns) {

            String gRaw = gen.getOrDefault(col, "");
            String rRaw = ref.getOrDefault(col, "");

            // Decide path: numeric vs text/date
            boolean isNumeric = numericColumns.contains(col);

            if (col.equalsIgnoreCase("conversion ratio")) {
                isNumeric = false;
            }

            // Guard #1: if column looks like a date column, force text/date path.
            if (looksLikeDateColumn(col)) {
                isNumeric = false;
            }
            // Guard #2: if either value looks like a date string, force text/date path.
            if (isNumeric && (looksLikeDateValue(gRaw) || looksLikeDateValue(rRaw))) {
                isNumeric = false;
            }

            SingleColumnDiff scd = new SingleColumnDiff();
            scd.column = col;
            scd.isNumeric = isNumeric;

            // ================== NUMERIC ==================
            if (isNumeric) {
                BigDecimal g = parseNumber(gRaw);
                BigDecimal r = parseNumber(rRaw);

                scd.genValue = (g == null ? "" : g.toPlainString());
                scd.refValue = (r == null ? "" : r.toPlainString());

                scd.isMatch = bothNullOrClose(g, r, tol);

                if (!scd.isMatch) {
                    BigDecimal delta = difference(g, r);
                    scd.note = "Δ=" + (delta == null ? "" : delta.toPlainString())
                            + " > tol " + tol.toPlainString();
                }
            }

            // ================== TEXT / DATE ==================
            else {

                String gNorm = normalizeCell(gRaw);
                String rNorm = normalizeCell(rRaw);

                scd.genValue = gNorm;
                scd.refValue = rNorm;

                // --- Both blank case ---
                if (StringUtils.isBlank(gNorm) && StringUtils.isBlank(rNorm)) {
                    scd.isMatch = true;
                    scd.note = "Both blank: value is blank in both sheets for column '" + col + "'";

                }

                // --- One blank, one non‑blank → mismatch ---
                else if (StringUtils.isBlank(gNorm) || StringUtils.isBlank(rNorm)) {
                    scd.isMatch = false;
                    scd.note = "Mismatch: one sheet has blank, other has value";

                }

                // --- Normal comparison ---
                else {
                    scd.isMatch = gNorm.equals(rNorm);
                    if (!scd.isMatch) {
                        scd.note = "Case/date-normalized mismatch";

                    }
                }
            }

            cd.columnDiffs.add(scd);
        }

        return cd;
    }

    // ======== Writers (CSV / HTML) ========
    private static void writeCsvOutputs(Path dir, String prefix, ComparisonResult res) throws IOException {
        // differences
        Path dif = dir.resolve(prefix + "_column_differences.csv");
        try (BufferedWriter w = Files.newBufferedWriter(dif, StandardCharsets.UTF_8)) {
            // header
            w.write("Key,Key Parts,Column,Generated,Reference,IsNumeric,Note");
            w.newLine();
            for (ColumnDiff cd : res.differences) {
                for (SingleColumnDiff scd : cd.columnDiffs) {
                    if (scd.isMatch) continue;
                    w.write(csvJoin(new String[]{
                            cd.key,
                            cd.keyParts,
                            scd.column,
                            scd.genValue,
                            scd.refValue,
                            scd.isNumeric ? "Y" : "N",
                            scd.note==null?"":scd.note
                    }));
                    w.newLine();
                }
            }
        }
        // missing in reference (present in generated)
        Path mir = dir.resolve(prefix + "_missing_in_reference.csv");
        try (BufferedWriter w = Files.newBufferedWriter(mir, StandardCharsets.UTF_8)) {
            w.write("Status,Key,Key Parts,Row#");
            w.newLine();
            for (MissingRecord m : res.onlyInGeneratedKeys) {
                w.write(csvJoin(new String[]{
                        "MISSING_IN_REFERENCE", m.key, m.keyParts, m.row.getOrDefault(ROW_INDEX_COL,"")
                })); w.newLine();
            }
        }
        // missing in generated (present in reference)
        Path mig = dir.resolve(prefix + "_missing_in_generated.csv");
        try (BufferedWriter w = Files.newBufferedWriter(mig, StandardCharsets.UTF_8)) {
            w.write("Status,Key,Key Parts,Row#");
            w.newLine();
            for (MissingRecord m : res.onlyInReferenceKeys) {
                w.write(csvJoin(new String[]{
                        "MISSING_IN_GENERATED", m.key, m.keyParts, m.row.getOrDefault(ROW_INDEX_COL,"")
                })); w.newLine();
            }
        }
        // duplicates
        Path dgen = dir.resolve(prefix + "_duplicates_in_generated.csv");
        writeDuplicatesCsv(dgen, res.duplicatesInGenerated, res.config.keyColumns);
        Path dref = dir.resolve(prefix + "_duplicates_in_reference.csv");
        writeDuplicatesCsv(dref, res.duplicatesInReference, res.config.keyColumns);
    }
    private static void writeDuplicatesCsv(Path out, List<Map<String, String>> dups, List<String> keyCols) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(out, StandardCharsets.UTF_8)) {
            w.write("Key,Key Parts,Row#");
            w.newLine();
            for (Map<String,String> r : dups) {
                String key = buildKey(r, keyCols);
                w.write(csvJoin(new String[]{
                        key, extractKeySlice(r, keyCols), r.getOrDefault(ROW_INDEX_COL,"")
                }));
                w.newLine();
            }
        }
    }
    private static void writeHtmlOutputs(Path dir, String prefix, ComparisonResult res) throws IOException {
        Path out = dir.resolve(prefix + "_summary.html");
        try (BufferedWriter w = Files.newBufferedWriter(out, StandardCharsets.UTF_8)) {
            w.write("<html><head><meta charset='utf-8'><title>Comparison Summary</title>");
            w.write("<style>body{font-family:Segoe UI,Arial} table{border-collapse:collapse} td,th{border:1px solid #ccc;padding:6px}</style>");
            w.write("</head><body>");
            w.write("<h2>Comparison Summary (" + escape(prefix) + ")</h2>");
            w.write("<ul>");
            w.write("<li>Generated rows: " + res.generatedRowCount + "</li>");
            w.write("<li>Reference rows: " + res.referenceRowCount + "</li>");
            w.write("<li>Generated unique keys: " + res.generatedUniqueKeys + "</li>");
            w.write("<li>Reference unique keys: " + res.referenceUniqueKeys + "</li>");
            w.write("<li>Matched keys: " + res.matchedKeys + "</li>");
            w.write("<li>Differences: " + res.differences.size() + "</li>");
            w.write("<li>Missing in Reference: " + res.onlyInGeneratedKeys.size() + "</li>");
            w.write("<li>Missing in Generated: " + res.onlyInReferenceKeys.size() + "</li>");
            w.write("<li>Duplicates (Gen/Ref): " + res.duplicatesInGenerated.size() + " / " + res.duplicatesInReference.size() + "</li>");
            w.write("</ul>");
            w.write("<h3>Differences</h3>");
            w.write("<table><tr><th>Key</th><th>Key Parts</th><th>Column</th><th>Generated</th><th>Reference</th><th>Note</th></tr>");
            for (ColumnDiff cd : res.differences) {
                for (SingleColumnDiff scd : cd.columnDiffs) {
                    if (scd.isMatch) continue;
                    w.write("<tr><td>" + escape(cd.key) + "</td><td>" + escape(cd.keyParts) + "</td><td>" +
                            escape(scd.column) + "</td><td>" + escape(scd.genValue) + "</td><td>" +
                            escape(scd.refValue) + "</td><td>" + escape(scd.note) + "</td></tr>");
                }
            }
            w.write("</table>");
            w.write("</body></html>");
        }
    }
    private static void printSummary(ComparisonResult r) {
        System.out.println("=== Contracted Comparison Summary [" + (r.config.outputPrefix==null?"":r.config.outputPrefix) + "] ===");
        System.out.println("Generated rows (post-filter): " + r.generatedRowCount);
        System.out.println("Reference rows: " + r.referenceRowCount);
        System.out.println("Unique keys (gen/ref): " + r.generatedUniqueKeys + " / " + r.referenceUniqueKeys);
        System.out.println("Matched keys: " + r.matchedKeys);
        System.out.println("Differences: " + r.differences.size());
        System.out.println("Missing in Reference: " + r.onlyInGeneratedKeys.size());
        System.out.println("Missing in Generated: " + r.onlyInReferenceKeys.size());
        System.out.println("Duplicates (gen/ref): " + r.duplicatesInGenerated.size() + " / " + r.duplicatesInReference.size());
    }
    // ======== Helpers ========
    private static void validateConfig(CompareConfig cfg) {
        if (cfg.keyColumns == null || cfg.keyColumns.isEmpty())
            throw new IllegalArgumentException("keyColumns must be provided");
        if (cfg.compareColumns == null || cfg.compareColumns.isEmpty())
            cfg.compareColumns = Collections.singletonList("price");
        // lower-case canonicalization
        cfg.keyColumns = lowerList(cfg.keyColumns);
        cfg.compareColumns = lowerList(cfg.compareColumns);
        cfg.numericColumns = lowerSet(cfg.numericColumns);
    }
    private static List<String> lowerList(List<String> in) {
        List<String> out = new ArrayList<>();
        for (String s : in) out.add(s.toLowerCase(Locale.ROOT));
        return out;
    }
    private static Set<String> lowerSet(Set<String> in) {
        Set<String> out = new HashSet<>();
        for (String s : in) out.add(s.toLowerCase(Locale.ROOT));
        return out;
    }
    private static String safePrefix(String sheet) {
        if (sheet == null || sheet.trim().isEmpty()) return "compare";
        String s = sheet.trim().toLowerCase(Locale.ROOT);
        s = s.replaceAll("[^a-z0-9]+", "_");
        s = s.replaceAll("_+", "_");
        return s;
    }
    private static MissingRecord buildMissing(String key, Map<String,String> row, List<String> keyCols, List<String> compareCols) {
        MissingRecord m = new MissingRecord();
        m.key = key;
        m.keyParts = extractKeySlice(row, keyCols);
        m.row = row;
        return m;
    }
    private static List<MissingRecord> toDetailedMissing(Set<String> keys, Map<String,Map<String,String>> src,
                                                         List<String> keyCols, List<String> compareCols) {
        List<MissingRecord> list = new ArrayList<>();
        for (String k : keys) list.add(buildMissing(k, src.get(k), keyCols, compareCols));
        return list;
    }
    private static String buildKey(Map<String,String> row, List<String> orderedColumns) {
        if (row == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i=0;i<orderedColumns.size();i++) {
            String h = orderedColumns.get(i);
            String v = safe(row.get(h));
            sb.append(v.toUpperCase(Locale.ROOT).trim());
            if (i < orderedColumns.size()-1) sb.append('\n');
        }
        return sb.toString();
    }
    private static String extractKeySlice(Map<String,String> row, List<String> keys) {
        StringBuilder sb = new StringBuilder();
        for (int i=0;i<keys.size();i++) {
            String k = keys.get(i);
            String v = safe(row.get(k));
            sb.append(k).append('=').append(csvEscape(v));
            if (i < keys.size()-1) sb.append(';');
        }
        return sb.toString();
    }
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
    private static String listSheetNames(Workbook wb) {
        StringBuilder sb = new StringBuilder();
        for (int i=0;i<wb.getNumberOfSheets();i++) {
            if (i>0) sb.append(", ");
            sb.append("'").append(wb.getSheetName(i)).append("'");
        }
        return sb.toString();
    }
    private static String normHeader(String s) {
        if (s == null) return "";
        String t = s.toLowerCase(Locale.ROOT).trim();
        t = t.replace('\u2013','-').replace('\u2014','-'); // en/em dash
        t = t.replaceAll("\\s+", " ");
        t = t.replaceAll("[^a-z0-9]+", " ").trim().replaceAll("\\s+", " ");
        return t;
    }
    private static void normalizeKeyValueInPlace(Map<String,String> row, String key) {
        if (row.containsKey(key)) {
            String v = safe(row.get(key));
            row.put(key, v.trim().toUpperCase(Locale.ROOT));
        }
    }
    private static void normalizeBooleanYNInPlace(Map<String,String> row, String key) {
        if (!row.containsKey(key)) return;
        String t = safe(row.get(key)).trim().toLowerCase(Locale.ROOT);
        if (t.isEmpty()) { row.put(key, ""); return; }
        if (t.equals("y") || t.equals("yes") || t.equals("true") || t.equals("1")) { row.put(key, "Y"); return; }
        if (t.equals("n") || t.equals("no") || t.equals("false") || t.equals("0")) { row.put(key, "N"); return; }
        row.put(key, t.toUpperCase(Locale.ROOT));
    }
    private static String normalizeCell(String s) {
        if (s == null) return "";
        return s.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    // >>> INSERTED HELPERS: detect repeated header-like rows and empty key rows
    private static boolean looksLikeRepeatedHeader(Map<String, String> row, Collection<String> canonCols) {
        if (row == null || canonCols == null || canonCols.isEmpty()) return false;
        int total = 0, hits = 0;
        for (String canon : canonCols) {
            String v = row.get(canon);
            if (v == null) continue;
            total++;
            if (normHeader(v).equals(canon)) hits++;
        }
        return total > 0 && hits >= Math.max(2, total / 2);
    }
    private static boolean allKeyColumnsEmpty(Map<String, String> row, List<String> keyCols) {
        if (row == null || keyCols == null || keyCols.isEmpty()) return false;
        for (String k : keyCols) {
            String v = row.get(k);
            if (v != null && !v.trim().isEmpty()) return false;
        }
        return true;
    }

    // Correct: escape backslashes inside Java string literals
    private static final Pattern NUMERIC_IN_TEXT =
            Pattern.compile("[\\-\\+]?\\d*\\.?\\d+");

    private static BigDecimal parseNumber(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty()) return null;
        try { return new BigDecimal(t.replaceAll(",", "")); } catch (Exception ignore) {}
        Matcher m = NUMERIC_IN_TEXT.matcher(t.replaceAll(",", ""));
        if (m.find()) try { return new BigDecimal(m.group()); } catch (Exception ignore) {}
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
    private static String safe(String s) { return s == null ? "" : s; }
    private static boolean isEmpty(String s) { return s == null || s.trim().isEmpty(); }
    private static String[] splitOriginDestination(String combined) {
        if (combined == null) return null;
        String s = combined.trim();
        if (s.isEmpty()) return null;
        String[] DELIMS = new String[]{" - ", " to ", " -> ", "→", ">", " / ", "/", " \t ", "\n", " – ", " — ", " - "};
        for (String d : DELIMS) {
            int pos = s.indexOf(d);
            if (pos > 0 && pos < s.length() - d.length()) {
                String left = s.substring(0, pos).trim();
                String right = s.substring(pos + d.length()).trim();
                if (!left.isEmpty() && !right.isEmpty()) return new String[]{left, right};
            }
        }
        String[] tokens = s.split("\\s{2,}");
        if (tokens.length == 2) return new String[]{tokens[0].trim(), tokens[1].trim()};
        return null;
    }
    private static String csvJoin(String[] arr) {
        StringBuilder sb = new StringBuilder();
        for (int i=0;i<arr.length;i++) {
            if (i>0) sb.append(',');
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
    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("&","&").replace("<","<").replace(">",">");
    }
}
