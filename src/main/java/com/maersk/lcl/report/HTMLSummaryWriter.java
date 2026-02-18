package com.maersk.lcl.report;


import com.maersk.lcl.compare.ContractRateComparator;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Java 8 compatible combined HTML summary generator.
 *
 * Output: <outputDir>/LCL_Comparison_Summary.html
 *
 * Renders:
 *  - Header + file links
 *  - Nav (jump to section)
 *  - For each ReportEntry (sorted by testNumber):
 *      Title row: "TEST CASE <number>     <SECTION NAME>"
 *      Stats (columns compared, matched count, mismatched count)
 *      Flat table of rows (Matched in green, Mismatched in red)
 */
public class HTMLSummaryWriter {

    public static void writeHtmlSummary(List<ReportEntry> entries, String outputDir) throws Exception {
        if (entries == null || entries.isEmpty()) {
            return;
        }

        // Make a copy and sort by test number (Java 8 compatible)
        List<ReportEntry> ordered = new ArrayList<ReportEntry>(entries);
        Collections.sort(ordered, new Comparator<ReportEntry>() {
            @Override
            public int compare(ReportEntry o1, ReportEntry o2) {
                return Integer.compare(o1.testNumber, o2.testNumber);
            }
        });

        File outFile = new File(outputDir, "LCL_Comparison_Summary.html");
        // Java 8: use OutputStreamWriter with UTF-8
        try (Writer w = new OutputStreamWriter(new FileOutputStream(outFile), StandardCharsets.UTF_8)) {

            // ---------- HTML Head ----------
            w.write("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\"/>\n");
            w.write("<title>LCL Contract Rate Comparison Summary</title>\n");
            w.write("<style>\n");
            w.write("body{font-family:Segoe UI,Arial,sans-serif;margin:16px;color:#222}\n");
            w.write("h1{margin:0 0 8px 0}\n");
            w.write(".files{margin:6px 0 16px 0;color:#333}\n");
            w.write(".files a{color:#0b66c3;text-decoration:none}\n");
            w.write(".files a:hover{text-decoration:underline}\n");
            w.write(".nav{margin:10px 0 18px 0;padding:8px;background:#f6f8fa;border:1px solid #e3e7ea}\n");
            w.write(".nav a{margin-right:12px;color:#333;text-decoration:none}\n");
            w.write(".nav a:hover{text-decoration:underline}\n");
            w.write(".section-title{background:#ffffb3;font-weight:bold;padding:8px 10px;border:1px solid #e0e0a0;margin-top:22px}\n");
            w.write(".stats{color:#555;margin:6px 0 8px 2px;font-size:13px}\n");
            w.write("table{border-collapse:collapse;width:100%;margin-bottom:18px}\n");
            w.write("th,td{border:1px solid #cfd8dc;padding:6px 8px;vertical-align:top}\n");
            w.write("th{background:#dbe8ff;text-align:left}\n");
            w.write(".ok{background:#ccffcc}\n");
            w.write(".bad{background:#ffcccc}\n");
            w.write(".muted{color:#777}\n");
            w.write(".footer{margin-top:20px;color:#666;font-size:12px}\n");
            w.write("</style>\n</head>\n<body>\n");

            // ---------- Header ----------
            w.write("<h1>LCL Contract Rate Comparison Summary</h1>\n");
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            w.write("<div class=\"muted\">Generated on " + esc(ts) + "</div>\n");

            // File links (Excel + this HTML)
            w.write("<div class=\"files\">\n");
            File xlsx = new File(outputDir, "LCL_Comparison_Summary.xlsx");
            w.write("Files generated:<br/>\n");
            if (xlsx.exists()) {
                String rel = relPath(outputDir, xlsx);
                w.write("<a href=\"" + esc(rel) + "\">" + esc(rel) + "</a><br/>\n");
            } else {
                w.write("<span class=\"muted\">(Excel not found yet: " + esc(xlsx.getPath()) + ")</span><br/>\n");
            }
            w.write("<a href=\"LCL_Comparison_Summary.html\">LCL_Comparison_Summary.html</a>\n");
            w.write("</div>\n");

            // ---------- Quick Nav ----------
            w.write("<div class=\"nav\"><strong>Jump to:</strong> ");
            for (int i = 0; i < ordered.size(); i++) {
                ReportEntry e = ordered.get(i);
                String anchor = toAnchor(e.section, e.testNumber);
                w.write("<a href=\"#"+ esc(anchor) +"\">" + esc("TEST CASE " + e.testNumber + "  " + e.section) + "</a>");
                if (i < ordered.size() - 1) {
                    w.write(" ");
                }
            }
            w.write("</div>\n");

            // ---------- Content per Section ----------
            for (ReportEntry e : ordered) {
                String anchor = toAnchor(e.section, e.testNumber);
                String title = "TEST CASE " + e.testNumber + "     " + e.section;

                w.write("<a id=\"" + esc(anchor) + "\"></a>\n");
                w.write("<div class=\"section-title\">" + esc(title) + "</div>\n");

                if (e.result == null) {
                    w.write("<div class=\"muted\">No result available.</div>\n");
                    continue;
                }

                // Build stats and output table rows
                Stats stats = buildStats(e.result);

                w.write("<div class=\"stats\">");
                w.write("Columns compared: " + stats.distinctColumns + " &middot; ");
                w.write("Matched: " + stats.matched + " &middot; ");
                w.write("Mismatched: " + stats.mismatched);
                w.write("</div>\n");

                if ((stats.matched + stats.mismatched) == 0) {
                    w.write("<div class=\"muted\">No rows to display.</div>\n");
                    continue;
                }

                // Table header
                w.write("<table>\n");
                w.write("<thead><tr>");
                w.write("<th>Pricing Key</th><th>Column</th><th>Status</th><th>Gen Value</th><th>Ref Value</th><th>Note</th>");
                w.write("</tr></thead>\n<tbody>\n");

                // Matched rows (green)
                if (e.result.matches != null) {
                    for (ContractRateComparator.ColumnDiff cd : e.result.matches) {
                        if (cd == null || cd.columnDiffs == null) continue;
                        String key = deriveKey(cd);
                        for (ContractRateComparator.SingleColumnDiff sc : cd.columnDiffs) {
                            if (sc == null) continue;
                            w.write("<tr class=\"ok\">");
                            w.write(td(esc(key)));
                            w.write(td(esc(nvl(sc.column))));
                            w.write(td("Matched"));
                            w.write(td(esc(nvl(sc.genValue))));
                            w.write(td(esc(nvl(sc.refValue))));
                            w.write(td(esc(nvl(sc.note))));
                            w.write("</tr>\n");
                        }
                    }
                }

                // Mismatched rows (red)
                if (e.result.differences != null) {
                    for (ContractRateComparator.ColumnDiff cd : e.result.differences) {
                        if (cd == null || cd.columnDiffs == null) continue;
                        String key = deriveKey(cd);
                        for (ContractRateComparator.SingleColumnDiff sc : cd.columnDiffs) {
                            if (sc == null) continue;
                            w.write("<tr class=\"bad\">");
                            w.write(td(esc(key)));
                            w.write(td(esc(nvl(sc.column))));
                            w.write(td("Mismatched"));
                            w.write(td(esc(nvl(sc.genValue))));
                            w.write(td(esc(nvl(sc.refValue))));
                            w.write(td(esc(nvl(sc.note))));
                            w.write("</tr>\n");
                        }
                    }
                }

                w.write("</tbody></table>\n");
            }

            // ---------- Footer ----------
            w.write("<div class=\"footer\">End of report.</div>\n");
            w.write("</body></html>");
        }
    }

    // ---------- Helpers ----------

    private static class Stats {
        int matched;
        int mismatched;
        int distinctColumns;
    }

    private static Stats buildStats(ContractRateComparator.ComparisonResult r) {
        Stats s = new Stats();
        Set<String> cols = new HashSet<String>();

        if (r.matches != null) {
            for (ContractRateComparator.ColumnDiff cd : r.matches) {
                if (cd == null || cd.columnDiffs == null) continue;
                for (ContractRateComparator.SingleColumnDiff sc : cd.columnDiffs) {
                    if (sc == null) continue;
                    s.matched++;
                    if (sc.column != null) cols.add(sc.column);
                }
            }
        }
        if (r.differences != null) {
            for (ContractRateComparator.ColumnDiff cd : r.differences) {
                if (cd == null || cd.columnDiffs == null) continue;
                for (ContractRateComparator.SingleColumnDiff sc : cd.columnDiffs) {
                    if (sc == null) continue;
                    s.mismatched++;
                    if (sc.column != null) cols.add(sc.column);
                }
            }
        }
        s.distinctColumns = cols.size();
        return s;
    }

    private static String deriveKey(ContractRateComparator.ColumnDiff cd) {
        if (cd.key != null && !cd.key.isEmpty()) {
            return cd.key;
        }
        if (cd.keyParts != null) {
            return cd.keyParts.toString();
        }
        return "(no key)";
    }

    private static String td(String v) {
        return "<td>" + v + "</td>";
    }

    private static String nvl(String s) {
        return (s == null) ? "" : s;
    }

    private static String esc(String s) {
        if (s == null) return "";
        // Basic HTML escaping
        String out = s.replace("&", "&amp;");
        out = out.replace("<", "&lt;");
        out = out.replace(">", "&gt;");
        out = out.replace("\"", "&quot;");
        return out;
    }

    private static String toAnchor(String section, int testNumber) {
        String base = (section == null ? "section" : section.toLowerCase(Locale.ROOT));
        // normalize to [a-z0-9-]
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
