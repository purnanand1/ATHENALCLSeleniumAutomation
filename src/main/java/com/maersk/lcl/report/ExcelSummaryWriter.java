package com.maersk.lcl.report;

import com.maersk.lcl.compare.ContractRateComparator;
import org.apache.poi.ss.SpreadsheetVersion;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.AreaReference;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFPivotTable;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileOutputStream;
import java.util.*;

/**
 * Java 8 compatible Excel summary generator.
 *
 * Output: <outputDir>/LCL_Comparison_Summary.xlsx
 *
 * Sheets:
 *  - "Data"    : Flat rows: Section | Pricing Key | Column | Status | Gen Value | Ref Value | Comments
 *  - "<Section>": Aggregated: Pricing Key | Columns Compared | Matched | Mismatched | Matched Values | Comments
 *  - "Pivots"  : Quick pivot (by Section and Column)
 *
 * Notes:
 *  - There is NO "Note" column. All messages are written into "Comments".
 *  - For matched rows, we add a comment only for "both blank" (as requested).
 */
public class ExcelSummaryWriter {

    public static void writeWorkbook(List<ReportEntry> entries, String outputDir) {
        if (entries == null || entries.isEmpty()) return;

        String filePath = outputDir + File.separator + "LCL_Comparison_Summary.xlsx";

        XSSFWorkbook wb = null;
        FileOutputStream fos = null;
        try {
            wb = new XSSFWorkbook();

            CellStyle hdr = headerStyle(wb);
            CellStyle norm = normalStyle(wb);
            CellStyle ok = fillStyle(wb, IndexedColors.LIGHT_GREEN);
            CellStyle bad = fillStyle(wb, IndexedColors.ROSE);

            // ---------------------- Data sheet ----------------------
            XSSFSheet data = wb.createSheet("Data");
            int[] dr = new int[]{0};
            Row dh = data.createRow(dr[0]++);
            writeRow(dh, hdr, "Section", "Pricing Key", "Column", "Status", "Gen Value", "Ref Value", "Comments");

            // Earliest test number per section (for the title sheets)
            Map<String, Integer> firstTestBySection = buildEarliestTestMap(entries);

            // Aggregation: Section -> (Key -> RowAgg)
            Map<String, Map<String, RowAgg>> agg = new LinkedHashMap<String, Map<String, RowAgg>>();

            for (int rei = 0; rei < entries.size(); rei++) {
                ReportEntry re = entries.get(rei);
                if (re == null) continue;
                String section = re.section;
                ContractRateComparator.ComparisonResult r = re.result;
                if (section == null || r == null) continue;

                Map<String, RowAgg> byKey = agg.get(section);
                if (byKey == null) {
                    byKey = new TreeMap<String, RowAgg>();
                    agg.put(section, byKey);
                }

                // ---- Process matches ----
                if (r.matches != null) {
                    for (int i = 0; i < r.matches.size(); i++) {
                        ContractRateComparator.ColumnDiff cd = r.matches.get(i);
                        if (cd == null || cd.columnDiffs == null) continue;

                        String key = (cd.key != null && !cd.key.isEmpty())
                                ? cd.key
                                : (cd.keyParts != null ? cd.keyParts.toString() : "(no key)");

                        RowAgg a = byKey.get(key);
                        if (a == null) {
                            a = new RowAgg();
                            byKey.put(key, a);
                        }

                        for (int si = 0; si < cd.columnDiffs.size(); si++) {
                            ContractRateComparator.SingleColumnDiff sc = cd.columnDiffs.get(si);
                            if (sc == null) continue;

                            if (sc.column != null) a.columnsCompared.add(sc.column);
                            a.matchedCount++;
                            a.matchedValues.add(nvl(sc.column) + " = " + safe(sc.genValue));

                            String comments = buildAutoComment(nvl(sc.column), sc.genValue, sc.refValue, sc.note, true);

                            // Write flat row in Data sheet
                            Row drw = data.createRow(dr[0]++);
                            writeCell(drw, 0, section, norm);
                            writeCell(drw, 1, key, norm);
                            writeCell(drw, 2, nvl(sc.column), norm);
                            writeCell(drw, 3, "Matched", ok);
                            writeCell(drw, 4, safe(sc.genValue), norm);
                            writeCell(drw, 5, safe(sc.refValue), norm);
                            writeCell(drw, 6, comments, isBlank(comments) ? norm : ok);

                            // Record "both blank" comment for summary if present
                            if (!isBlank(comments)) {
                                a.comments.add(comments);
                            }
                        }
                    }
                }

                // ---- Process differences ----
                if (r.differences != null) {
                    for (int i = 0; i < r.differences.size(); i++) {
                        ContractRateComparator.ColumnDiff cd = r.differences.get(i);
                        if (cd == null || cd.columnDiffs == null) continue;

                        String key = (cd.key != null && !cd.key.isEmpty())
                                ? cd.key
                                : (cd.keyParts != null ? cd.keyParts.toString() : "(no key)");

                        RowAgg a = byKey.get(key);
                        if (a == null) {
                            a = new RowAgg();
                            byKey.put(key, a);
                        }

                        for (int si = 0; si < cd.columnDiffs.size(); si++) {
                            ContractRateComparator.SingleColumnDiff sc = cd.columnDiffs.get(si);
                            if (sc == null) continue;

                            if (sc.column != null) a.columnsCompared.add(sc.column);
                            a.mismatchedCount++;

                            String comments = buildAutoComment(nvl(sc.column), sc.genValue, sc.refValue, sc.note, false);
                            if (!isBlank(comments)) a.comments.add(comments);

                            // Write flat row in Data sheet
                            Row drw = data.createRow(dr[0]++);
                            writeCell(drw, 0, section, norm);
                            writeCell(drw, 1, key, norm);
                            writeCell(drw, 2, nvl(sc.column), norm);
                            writeCell(drw, 3, "Mismatched", bad);
                            writeCell(drw, 4, safe(sc.genValue), norm);
                            writeCell(drw, 5, safe(sc.refValue), norm);
                            writeCell(drw, 6, comments, bad);
                        }
                    }
                }
            }

            autosize(data, 7);

            // ---------------- Per-section aggregated sheets ----------------
            Map<String, XSSFSheet> secSheets = new LinkedHashMap<String, XSSFSheet>();
            Map<String, Integer> secRowIdx = new LinkedHashMap<String, Integer>();

            // Create & fill per-section
            for (Map.Entry<String, Map<String, RowAgg>> sec : agg.entrySet()) {
                String section = sec.getKey();

                ensureSectionSheet(wb, section, firstTestBySection, hdr, secSheets, secRowIdx);

                XSSFSheet sh = secSheets.get(section);
                int idx = secRowIdx.get(section); // starts at 2 (after title + header)

                for (Map.Entry<String, RowAgg> e : sec.getValue().entrySet()) {
                    String key = e.getKey();
                    RowAgg a = e.getValue();

                    Row row = sh.createRow(idx++);
                    writeCell(row, 0, key, norm);
                    writeCell(row, 1, joinCsv(a.columnsCompared), norm);
                    writeCell(row, 2, a.matchedCount, norm);
                    writeCell(row, 3, a.mismatchedCount, a.mismatchedCount == 0 ? ok : bad);
                    writeCell(row, 4, joinWithNewline(a.matchedValues), norm);
                    writeCell(row, 5, joinSemi(a.comments), a.mismatchedCount == 0 ? ok : bad);
                }

                secRowIdx.put(section, idx);
                autosize(sh, 6);
            }

            // ---------------- Pivot sheet ----------------
            XSSFSheet piv = wb.createSheet("Pivots");
            createMismatchPivot(data, piv);

            // ---------------- Save ----------------
            fos = new FileOutputStream(filePath);
            wb.write(fos);
            fos.flush();

            System.out.println("Excel summary written: " + filePath);

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (Exception ignore) {
                }
            }
            if (wb != null) {
                try {
                    wb.close();
                } catch (Exception ignore) {
                }
            }
        }
    }

    // ---- Sheet creation with TITLE row ----
    private static void ensureSectionSheet(
            XSSFWorkbook wb,
            String section,
            Map<String, Integer> firstTestBySection,
            CellStyle headerStyle,
            Map<String, XSSFSheet> secSheets,
            Map<String, Integer> secRowIdx
    ) {
        if (secSheets.containsKey(section)) return;

        XSSFSheet sh = wb.createSheet(trim(section));
        secSheets.put(section, sh);

        Integer num = firstTestBySection.get(section);
        String title = (num != null && num > 0)
                ? ("TEST CASE " + num + "     " + section)
                : section;

        Row t = sh.createRow(0);
        Cell c = t.createCell(0, CellType.STRING);
        c.setCellValue(title);

        CellStyle ts = wb.createCellStyle();
        Font f = wb.createFont();
        f.setBold(true);
        f.setFontHeightInPoints((short) 12);
        ts.setFont(f);
        ts.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
        ts.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        addBorders(ts);
        c.setCellStyle(ts);

        // Title merged across 6 columns (0..5)
        sh.addMergedRegion(new CellRangeAddress(0, 0, 0, 5));

        Row h = sh.createRow(1);
        writeRow(h, headerStyle,
                "Pricing Key",
                "Columns Compared",
                "Matched",
                "Mismatched",
                "Matched Values",
                "Comments"
        );

        // Optional UX: keep title + header frozen
        sh.createFreezePane(0, 2);

        secRowIdx.put(section, 2);
    }

    // ---- Helpers & styles ----
    private static class RowAgg {
        Set<String> columnsCompared = new LinkedHashSet<String>();
        int matchedCount = 0;
        int mismatchedCount = 0;
        List<String> matchedValues = new ArrayList<String>();
        List<String> comments = new ArrayList<String>();
    }

    private static Map<String, Integer> buildEarliestTestMap(List<ReportEntry> entries) {
        Map<String, Integer> m = new HashMap<String, Integer>();
        if (entries == null) return m;
        for (int i = 0; i < entries.size(); i++) {
            ReportEntry r = entries.get(i);
            if (r == null || r.section == null) continue;
            Integer prev = m.get(r.section);
            if (prev == null || r.testNumber < prev) {
                m.put(r.section, r.testNumber);
            }
        }
        return m;
    }

    private static void writeRow(Row r, CellStyle s, String... vals) {
        for (int i = 0; i < vals.length; i++) writeCell(r, i, vals[i], s);
    }

    private static void writeCell(Row r, int c, String v, CellStyle s) {
        Cell cell = r.createCell(c, CellType.STRING);
        cell.setCellValue(v);
        if (s != null) cell.setCellStyle(s);
    }

    private static void writeCell(Row r, int c, int v, CellStyle s) {
        Cell cell = r.createCell(c, CellType.NUMERIC);
        cell.setCellValue(v);
        if (s != null) cell.setCellStyle(s);
    }

    private static void autosize(Sheet sh, int cols) {
        for (int i = 0; i < cols; i++) {
            try {
                sh.autoSizeColumn(i);
            } catch (Exception ignored) {
            }
        }
    }

    private static String nvl(String s) {
        return (s == null) ? "" : s;
    }

    private static String safe(String s) {
        return (s == null) ? "" : s;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static void addBorders(CellStyle s) {
        s.setBorderBottom(BorderStyle.THIN);
        s.setBorderTop(BorderStyle.THIN);
        s.setBorderLeft(BorderStyle.THIN);
        s.setBorderRight(BorderStyle.THIN);
    }

    private static CellStyle headerStyle(XSSFWorkbook wb) {
        CellStyle s = wb.createCellStyle();
        Font f = wb.createFont();
        f.setBold(true);
        s.setFont(f);
        s.setFillForegroundColor(IndexedColors.LIGHT_CORNFLOWER_BLUE.getIndex());
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        addBorders(s);
        return s;
    }

    private static CellStyle normalStyle(XSSFWorkbook wb) {
        CellStyle s = wb.createCellStyle();
        addBorders(s);
        s.setWrapText(true);
        return s;
    }

    private static CellStyle fillStyle(XSSFWorkbook wb, IndexedColors color) {
        CellStyle s = normalStyle(wb);
        s.setFillForegroundColor(color.getIndex());
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return s;
    }

    private static void createMismatchPivot(XSSFSheet dataSheet, XSSFSheet pivotSheet) {
        int last = dataSheet.getLastRowNum();
        if (last < 1) return;

        AreaReference src = new AreaReference(
                new CellReference(0, 0),  // A1
                new CellReference(last, 6), // G{last+1}
                SpreadsheetVersion.EXCEL2007
        );

        CellReference pos = new CellReference("A3");
        XSSFPivotTable pivot = pivotSheet.createPivotTable(src, pos, dataSheet);

        // Row labels
        pivot.addRowLabel(0); // Section
        pivot.addRowLabel(2); // Column

        // Filter
        pivot.addReportFilter(3); // Status

        // Values
        pivot.addColumnLabel(DataConsolidateFunction.COUNT, 1, "Count of Keys");

        pivotSheet.createFreezePane(0, 2);
    }

    private static String trim(String n) {
        if (n == null || n.trim().isEmpty()) return "Section";
        String s = n.trim();
        return (s.length() > 28) ? s.substring(0, 28) : s;
    }

    private static String joinCsv(Collection<String> items) {
        if (items == null || items.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        Iterator<String> it = items.iterator();
        while (it.hasNext()) {
            String v = it.next();
            sb.append(nvl(v));
            if (it.hasNext()) sb.append(", ");
        }
        return sb.toString();
    }

    private static String joinWithNewline(Collection<String> items) {
        if (items == null || items.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        Iterator<String> it = items.iterator();
        while (it.hasNext()) {
            String v = it.next();
            sb.append(nvl(v));
            if (it.hasNext()) sb.append("\n");
        }
        return sb.toString();
    }

    private static String joinSemi(Collection<String> items) {
        if (items == null || items.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        Iterator<String> it = items.iterator();
        while (it.hasNext()) {
            String v = it.next();
            sb.append(nvl(v));
            if (it.hasNext()) sb.append("; ");
        }
        return sb.toString();
    }

    private static String buildAutoComment(String column, String gen, String ref, String note, boolean isMatch) {
        String col = (column == null) ? "" : column;

        boolean gBlank = isBlank(gen);
        boolean rBlank = isBlank(ref);

        String base;
        if (isMatch) {
            base = (gBlank && rBlank)
                    ? "Both blank: value is blank in both sheets for column '" + col + "'"
                    : "";
        } else {
            if (gBlank && !rBlank) {
                base = "Generated blank: reference has value '" + safe(ref) + "' for column '" + col + "'";
            } else if (!gBlank && rBlank) {
                base = "Reference blank: generated has value '" + safe(gen) + "' for column '" + col + "'";
            } else {
                base = "Mismatch: gen='" + safe(gen) + "' vs ref='" + safe(ref) + "'";
            }
        }

        // Append note ONLY if it adds something new (not equal ignoring case/trim and punctuation).
        if (!isBlank(note)) {
            String baseNorm = normalizeForCompare(base);
            String noteNorm = normalizeForCompare(note);
            if (isBlank(base)) {
                base = note.trim();
            } else if (!baseNorm.equals(noteNorm)) {
                base = base + " — " + note.trim();
            }
        }
        return base;
    }

    private static String normalizeForCompare(String s) {
        if (s == null) return "";
        // Trim, collapse spaces, remove trailing punctuation to reduce false “differences”.
        String t = s.trim().replaceAll("\\s+", " ");
        t = t.replaceAll("[\\p{Punct}]+$", ""); // strip trailing punctuation like '.', ':'
        return t.toLowerCase(Locale.ROOT);
    }
}