package com.maersk.lcl.report;

import com.maersk.lcl.compare.ContractRateComparator;
import org.testng.IReporter;
import org.testng.ISuite;
import org.testng.xml.XmlSuite;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * TestNG Reporter that generates a combined HTML summary and triggers ExcelSummaryWriter.
 * Output (by TestNG): <project>/test-output/LCL_Comparison_Summary.html
 *
 * Layout (per section):
 *  - Title: "TEST CASE <number>     <SECTION NAME>"
 *  - Composite Key Columns row (colspan=6)
 *  - Aggregated table with 6 columns:
 *      Pricing Key | Columns Compared | Matched | Mismatched | Matched Values | Comments
 *
 * Notes:
 *  - All explanatory text (including 'both blank', case/trim/date notes, etc.) is written to "Comments".
 *  - There is NO separate "Note" column anywhere.
 */
public class LCLHtmlReporter implements IReporter {

    @Override
    public void generateReport(List<XmlSuite> xmlSuites,
                               List<ISuite> suites,
                               String outputDirectory) {

        // Ensure output dir exists (TestNG passes <project>/test-output here)
        File outDir = new File(outputDirectory);
        outDir.mkdirs();

        // Always write Excel first (so the link in HTML is valid)
        try {
            ExcelSummaryWriter.writeWorkbook(ReportStore.entries, outputDirectory);
        } catch (Exception e) {
            e.printStackTrace();
        }

        File outFile = new File(outputDirectory, "LCL_Comparison_Summary.html");
        Writer w = null;
        try {
            w = new OutputStreamWriter(new FileOutputStream(outFile), StandardCharsets.UTF_8);
            String html = buildHtml(ReportStore.entries, outputDirectory);
            w.write(html);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (w != null) {
                try { w.close(); } catch (Exception ignore) {}
            }
        }
    }

    // ---------------------------------------------------------------------
    // HTML builder
    // ---------------------------------------------------------------------
    private String buildHtml(List<ReportEntry> entries, String outputDir) {

        StringBuilder sb = new StringBuilder(128_000);

        // -------- Head --------
        sb.append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\"/>\n")
                .append("<title>LCL Contract Rate Comparison Summary</title>\n")
                .append("<style>\n")
                .append("body{font-family:Segoe UI,Arial,sans-serif;margin:16px;color:#222}\n")
                .append("h1{margin:0 0 8px 0}\n")
                .append(".files{margin:6px 0 16px 0;color:#333}\n")
                .append(".files a{color:#0b66c3;text-decoration:none}\n")
                .append(".files a:hover{text-decoration:underline}\n")
                .append(".nav{margin:10px 0 18px 0;padding:8px;background:#f6f8fa;border:1px solid #e3e7ea}\n")
                .append(".nav a{margin-right:12px;color:#333;text-decoration:none}\n")
                .append(".nav a:hover{text-decoration:underline}\n")
                .append(".section-title{background:#ffffb3;font-weight:bold;padding:8px 10px;border:1px solid #e0e0a0;margin-top:22px}\n")
                .append(".stats{color:#555;margin:6px 0 8px 2px;font-size:13px}\n")
                .append("table{border-collapse:collapse;width:100%;margin-bottom:18px}\n")
                .append("th,td{border:1px solid #cfd8dc;padding:6px 8px;vertical-align:top}\n")
                .append("th{background:#dbe8ff;text-align:left}\n")
                .append(".ok{background:#ccffcc}\n")
                .append(".bad{background:#ffcccc}\n")
                .append(".muted{color:#777}\n")
                .append(".footer{margin-top:20px;color:#666;font-size:12px}\n")
                .append("</style>\n</head>\n<body>\n");

        // -------- Header --------
        sb.append("<h1>LCL Contract Rate Comparison Summary</h1>\n");

        sb.append("<div class=\"files\">Files generated:<br/>\n");
        File xlsx = new File(outputDir, "LCL_Comparison_Summary.xlsx");
        if (xlsx.exists()) {
            String rel = relPath(outputDir, xlsx);
            sb.append("<a href=\"").append(esc(rel)).append("\">").append(esc(rel)).append("</a><br/>\n");
        } else {
            sb.append("<span class=\"muted\">(Excel not found yet: ")
                    .append(esc(xlsx.getPath())).append(")</span><br/>\n");
        }
        sb.append("<a href=\"LCL_Comparison_Summary.html\">LCL_Comparison_Summary.html</a>\n</div>\n");

        // No entries? Short-circuit with message.
        if (entries == null || entries.isEmpty()) {
            sb.append("<div class=\"muted\">No comparison entries were recorded.</div>")
                    .append("</body></html>");
            return sb.toString();
        }

        // Order sections (canonical order) + include any new sections at end
        List<String> order = new ArrayList<String>();
        order.add("OCEAN CONTRACTED");
        order.add("ORIGIN CONTRACTED");
        order.add("DESTINATION CONTRACTED");
        order.add("ORIGIN PRICE + UOM");

        // Discover additional sections not in the canonical list
        Set<String> seen = new LinkedHashSet<String>(order);
        for (int i = 0; i < entries.size(); i++) {
            ReportEntry re = entries.get(i);
            if (re != null && re.section != null && !seen.contains(re.section)) {
                order.add(re.section);
                seen.add(re.section);
            }
        }

        // Build: earliest test number per section (for the title)
        Map<String, Integer> firstTestBySection = new HashMap<String, Integer>();
        for (int i = 0; i < entries.size(); i++) {
            ReportEntry re = entries.get(i);
            if (re == null || re.section == null) continue;
            Integer prev = firstTestBySection.get(re.section);
            if (prev == null || re.testNumber < prev) {
                firstTestBySection.put(re.section, re.testNumber);
            }
        }

        // Group entries by section
        Map<String, List<ReportEntry>> grouped = new LinkedHashMap<String, List<ReportEntry>>();
        for (int i = 0; i < order.size(); i++) {
            grouped.put(order.get(i), new ArrayList<ReportEntry>());
        }
        for (int i = 0; i < entries.size(); i++) {
            ReportEntry e = entries.get(i);
            if (e == null || e.section == null) continue;
            List<ReportEntry> lst = grouped.get(e.section);
            if (lst == null) {
                lst = new ArrayList<ReportEntry>();
                grouped.put(e.section, lst);
            }
            lst.add(e);
        }

        // Quick nav
        sb.append("<div class=\"nav\"><strong>Jump to:</strong> ");
        for (int i = 0; i < order.size(); i++) {
            String section = order.get(i);
            List<ReportEntry> secList = grouped.get(section);
            if (secList == null || secList.isEmpty()) continue;
            int tnum = firstSafe(firstTestBySection.get(section));
            String anchor = toAnchor(section, tnum);
            sb.append("<a href=\"#").append(esc(anchor)).append("\">")
                    .append(esc("TEST CASE " + tnum + "  " + section))
                    .append("</a> ");
        }
        sb.append("</div>\n");

        // Render each section
        for (int oi = 0; oi < order.size(); oi++) {
            String section = order.get(oi);
            List<ReportEntry> secList = grouped.get(section);
            if (secList == null || secList.isEmpty()) continue;

            int tnum = firstSafe(firstTestBySection.get(section));
            String title = "TEST CASE " + tnum + "     " + section;
            String anchor = toAnchor(section, tnum);

            // Section Header with anchor
            sb.append("<a id=\"").append(esc(anchor)).append("\"></a>\n");
            sb.append("<div class=\"section-title\">").append(esc(title)).append("</div>\n");

            // Extract Composite Key header (first non-null)
            String compositeKeyHeader = "";
            for (int i = 0; i < secList.size(); i++) {
                ReportEntry re = secList.get(i);
                if (re != null &&
                        re.result != null &&
                        re.result.config != null &&
                        re.result.config.keyColumns != null) {
                    compositeKeyHeader = joinCsv(re.result.config.keyColumns);
                    break;
                }
            }

            // Aggregate rows: key -> RowAgg
            Map<String, RowAgg> rows = new TreeMap<String, RowAgg>();
            for (int i = 0; i < secList.size(); i++) {
                ReportEntry re = secList.get(i);
                if (re == null || re.result == null) continue;
                ContractRateComparator.ComparisonResult r = re.result;

                // matches
                if (r.matches != null) {
                    for (int mi = 0; mi < r.matches.size(); mi++) {
                        ContractRateComparator.ColumnDiff cd = r.matches.get(mi);
                        if (cd == null || cd.columnDiffs == null) continue;
                        String key = deriveKey(cd);
                        RowAgg agg = getAgg(rows, key);

                        for (int si = 0; si < cd.columnDiffs.size(); si++) {
                            ContractRateComparator.SingleColumnDiff sc = cd.columnDiffs.get(si);
                            if (sc == null) continue;

                            if (sc.column != null) agg.columnsCompared.add(sc.column);
                            agg.matchedCount++;

                            // record matched value (gen side) as-is
                            agg.matchedValues.add(nvl(sc.column) + " = " + safe(sc.genValue));

                            // Explicitly log both-blank in comments (as requested)
                            if (isBlank(sc.genValue) && isBlank(sc.refValue)) {
                                String msg = buildAutoComment(nvl(sc.column), sc.genValue, sc.refValue, sc.note, true);
                                if (!isBlank(msg)) agg.comments.add(msg);
                            }
                        }
                    }
                }

                // differences
                if (r.differences != null) {
                    for (int di = 0; di < r.differences.size(); di++) {
                        ContractRateComparator.ColumnDiff cd = r.differences.get(di);
                        if (cd == null || cd.columnDiffs == null) continue;
                        String key = deriveKey(cd);
                        RowAgg agg = getAgg(rows, key);

                        for (int si = 0; si < cd.columnDiffs.size(); si++) {
                            ContractRateComparator.SingleColumnDiff sc = cd.columnDiffs.get(si);
                            if (sc == null) continue;

                            if (sc.column != null) agg.columnsCompared.add(sc.column);
                            agg.mismatchedCount++;

                            String msg = buildAutoComment(nvl(sc.column), sc.genValue, sc.refValue, sc.note, false);
                            if (!isBlank(msg)) agg.comments.add(msg);
                        }
                    }
                }
            }

            // Render table (composite key header + rows)
            sb.append("<table>\n");
            sb.append("<tr>")
                    .append("<th colspan='6' style='background:#f2f2f2;color:#000;'>")
                    .append("Composite Key Columns: ").append(esc(compositeKeyHeader))
                    .append("</th></tr>\n");

            sb.append("<tr>")
                    .append("<th>Pricing Key</th>")
                    .append("<th>Columns Compared</th>")
                    .append("<th>Matched</th>")
                    .append("<th>Mismatched</th>")
                    .append("<th>Matched Values</th>")
                    .append("<th>Comments</th>")
                    .append("</tr>\n");

            for (Map.Entry<String, RowAgg> e : rows.entrySet()) {
                String key = e.getKey();
                RowAgg a = e.getValue();
                boolean ok = (a.mismatchedCount == 0);
                String rowCls = ok ? "ok" : "bad";

                sb.append("<tr class=\"").append(rowCls).append("\">");
                sb.append(td(esc(key)));
                sb.append(td(esc(joinCsv(a.columnsCompared))));
                sb.append(td(Integer.toString(a.matchedCount)));
                sb.append(td(Integer.toString(a.mismatchedCount)));
                sb.append(td(escapeBr(joinWithNewline(a.matchedValues))));
                sb.append(td(esc(joinSemi(a.comments))));
                sb.append("</tr>\n");
            }

            sb.append("</table>\n");
        }

        // Footer
        sb.append("<div class=\"footer\">End of report.</div>\n</body></html>");
        return sb.toString();
    }

    // ---------------------------------------------------------------------
    // Helpers (Java 8 friendly)
    // ---------------------------------------------------------------------
    private static class RowAgg {
        Set<String> columnsCompared = new LinkedHashSet<String>();
        int matchedCount = 0;
        int mismatchedCount = 0;
        List<String> matchedValues = new ArrayList<String>();
        List<String> comments = new ArrayList<String>();
    }

    private static RowAgg getAgg(Map<String, RowAgg> rows, String key) {
        RowAgg a = rows.get(key);
        if (a == null) {
            a = new RowAgg();
            rows.put(key, a);
        }
        return a;
    }

    private static int firstSafe(Integer i) {
        return (i == null || i <= 0) ? 0 : i;
    }

    private static String deriveKey(ContractRateComparator.ColumnDiff cd) {
        if (cd.key != null && !cd.key.isEmpty()) return cd.key;
        if (cd.keyParts != null) return cd.keyParts.toString();
        return "(no key)";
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

    private static String joinCsv(Collection<String> items) {
        if (items == null || items.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        Iterator<String> it = items.iterator();
        while (it.hasNext()) {
            sb.append(nvl(it.next()));
            if (it.hasNext()) sb.append(", ");
        }
        return sb.toString();
    }

    private static String joinWithNewline(Collection<String> items) {
        if (items == null || items.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        Iterator<String> it = items.iterator();
        while (it.hasNext()) {
            sb.append(nvl(it.next()));
            if (it.hasNext()) sb.append("\n");
        }
        return sb.toString();
    }

    private static String joinSemi(Collection<String> items) {
        if (items == null || items.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        Iterator<String> it = items.iterator();
        while (it.hasNext()) {
            sb.append(nvl(it.next()));
            if (it.hasNext()) sb.append("; ");
        }
        return sb.toString();
    }

    private static String td(String v) {
        return "<td>" + v + "</td>";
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

    /** Proper HTML escaping for &, <, >, " */
    private static String esc(String s) {
        if (s == null) return "";
        String out = s.replace("&", "&amp;");
        out = out.replace("<", "&lt;");
        out = out.replace(">", "&gt;");
        out = out.replace("\"", "&quot;");
        return out;
    }

    /** Convert newlines to <br/> with escaping */
    private static String escapeBr(String s) {
        if (s == null || s.isEmpty()) return "";
        return esc(s).replace("\n", "<br/>");
    }

    private static String toAnchor(String section, int testNumber) {
        String base = (section == null ? "section" : section.toLowerCase(Locale.ROOT));
        base = base.replaceAll("[^a-z0-9]+", "-");
        return base + "-" + testNumber;
    }

    private static String relPath(String outputDir, File f) {
        try {
            String p = f.getCanonicalPath().replace('\\', '/');
            String o = new File(outputDir).getCanonicalPath().replace('\\', '/');
            if (p.startsWith(o)) {
                String r = p.substring(o.length());
                if (r.startsWith("/")) r = r.substring(1);
                return r;
            }
            return f.getName();
        } catch (Exception ex) {
            return f.getName();
        }
    }
}