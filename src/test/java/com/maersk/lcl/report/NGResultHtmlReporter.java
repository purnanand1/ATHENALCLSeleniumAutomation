package com.maersk.lcl.report;

import org.testng.*;
import org.testng.xml.XmlSuite;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Simple TestNG results reporter (Java 8).
 * Generates: <project>/test-output/NG_Test_Results_Summary.html
 *
 * Columns:
 *  # | Test Case | Class | Method | Status | Duration (ms) | Reason
 *
 * "Reason" shows:
 *  - FAIL: Throwable message (first line) + optional custom reason if provided.
 *  - SKIP: Skip reason from throwable or attribute "reason".
 *  - PASS: If you set ITestResult attribute "reason", it will be printed; else blank.
 *
 * To enable: Add as <listener> in testng.xml (see below).
 */
public class NGResultHtmlReporter implements IReporter {

    @Override
    public void generateReport(List<XmlSuite> xmlSuites, List<ISuite> suites, String outputDirectory) {
        List<Row> rows = new ArrayList<Row>();
        Totals totals = new Totals();

        // Gather all ITestResults across all suites
        for (int si = 0; si < suites.size(); si++) {
            ISuite suite = suites.get(si);
            Map<String, ISuiteResult> results = suite.getResults();

            for (ISuiteResult sr : results.values()) {
                ITestContext ctx = sr.getTestContext();

                collect(rows, totals, ctx.getPassedTests(), "PASS");
                collect(rows, totals, ctx.getFailedTests(), "FAIL");
                collect(rows, totals, ctx.getSkippedTests(), "SKIP");
            }
        }

        // Sort by status (FAIL, SKIP, PASS) then by start time
        Collections.sort(rows, new Comparator<Row>() {
            @Override
            public int compare(Row a, Row b) {
                int sComp = statusRank(a.status) - statusRank(b.status);
                if (sComp != 0) return sComp;
                return Long.compare(a.startMs, b.startMs);
            }
        });

        // Write HTML
        File outDir = new File(outputDirectory);
        if (!outDir.exists()) outDir.mkdirs();

        File out = new File(outDir, "NG_Test_Results_Summary.html");
        Writer w = null;
        try {
            w = new OutputStreamWriter(new FileOutputStream(out), StandardCharsets.UTF_8);
            w.write(buildHtml(rows, totals));
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (w != null) try { w.close(); } catch (Exception ignore) {}
        }
    }

    // ------------------------ data collection ------------------------

    private void collect(List<Row> rows, Totals totals, IResultMap map, String status) {
        if (map == null) return;
        Set<ITestResult> results = map.getAllResults();
        if (results == null) return;

        for (ITestResult r : results) {
            Row row = new Row();
            row.status = status;
            row.className = nvl(r.getTestClass() != null ? r.getTestClass().getName() : "");
            row.methodName = nvl(r.getMethod() != null ? r.getMethod().getMethodName() : "");
            row.testCase = buildTestCaseName(r);
            row.durationMs = r.getEndMillis() - r.getStartMillis();
            row.startMs = r.getStartMillis();
            row.reason = extractReason(r, status);

            rows.add(row);

            totals.total++;
            if ("PASS".equals(status)) totals.pass++;
            else if ("FAIL".equals(status)) totals.fail++;
            else if ("SKIP".equals(status)) totals.skip++;
        }
    }

    private String buildTestCaseName(ITestResult r) {
        // Prefer @Test(description=...) if present; else Class#Method
        String description = r.getMethod() != null ? r.getMethod().getDescription() : null;
        if (description != null && !description.trim().isEmpty()) {
            return description.trim();
        }
        String cls = r.getTestClass() != null ? r.getTestClass().getName() : "";
        String mtd = r.getMethod() != null ? r.getMethod().getMethodName() : "";
        return cls + "#" + mtd;
    }

    private String extractReason(ITestResult r, String status) {
        // 1) Attribute "reason" (you can set this in your test)
        Object attr = r.getAttribute("reason");
        String attrReason = (attr == null) ? "" : attr.toString().trim();

        // 2) Throwable first line (if present)
        String throwableMsg = "";
        Throwable t = r.getThrowable();
        if (t != null) {
            String s = t.getMessage();
            if (s == null || s.trim().isEmpty()) {
                throwableMsg = t.toString();
            } else {
                // Only first line—clean and concise
                int nl = s.indexOf('\n');
                throwableMsg = (nl >= 0) ? s.substring(0, nl) : s;
            }
        }

        if ("PASS".equals(status)) {
            // If you set a custom pass reason, show it; else blank.
            return attrReason;
        }
        if ("SKIP".equals(status)) {
            // Prefer throwable reason; else custom reason
            if (!isBlank(throwableMsg)) return throwableMsg;
            return attrReason;
        }
        // FAIL → Prefer throwable; if empty, show custom reason as fallback.
        if (!isBlank(throwableMsg)) return throwableMsg;
        return attrReason;
    }

    private static int statusRank(String s) {
        if ("FAIL".equals(s)) return 0;
        if ("SKIP".equals(s)) return 1;
        return 2; // PASS last
    }

    // ------------------------ html builder ------------------------

    private String buildHtml(List<Row> rows, Totals totals) {
        StringBuilder sb = new StringBuilder(64_000);
        sb.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"utf-8\"/>")
                .append("<title>NG Test Results Summary</title>")
                .append("<style>")
                .append("body{font-family:Segoe UI,Arial,sans-serif;margin:16px;color:#222}")
                .append("h1{margin:0 0 8px 0}")
                .append(".muted{color:#777}")
                .append(".stats{margin:6px 0 12px 0}")
                .append("table{border-collapse:collapse;width:100%;margin-top:8px}")
                .append("th,td{border:1px solid #cfd8dc;padding:6px 8px;vertical-align:top}")
                .append("th{background:#dbe8ff}")
                .append(".ok{background:#ccffcc}")
                .append(".bad{background:#ffcccc}")
                .append(".skip{background:#fff3cd}")
                .append("</style></head><body>");

        sb.append("<h1>NG Test Results Summary</h1>");
        sb.append("<div class='muted'>Generated: ").append(esc(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()))).append("</div>");

        sb.append("<div class='stats'>")
                .append("Total: ").append(totals.total)
                .append(" &middot; Pass: ").append(totals.pass)
                .append(" &middot; Fail: ").append(totals.fail)
                .append(" &middot; Skip: ").append(totals.skip)
                .append("</div>");

        if (rows.isEmpty()) {
            sb.append("<div class='muted'>No test results.</div></body></html>");
            return sb.toString();
        }

        sb.append("<table><thead><tr>")
                .append("<th>#</th>")
                .append("<th>Test Case</th>")
                .append("<th>Class</th>")
                .append("<th>Method</th>")
                .append("<th>Status</th>")
                .append("<th>Duration (ms)</th>")
                .append("<th>Reason</th>")
                .append("</tr></thead><tbody>");

        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            String cls = "PASS".equals(r.status) ? "ok" : ("FAIL".equals(r.status) ? "bad" : "skip");

            sb.append("<tr class='").append(cls).append("'>")
                    .append(td(Integer.toString(i + 1)))
                    .append(td(esc(r.testCase)))
                    .append(td(esc(r.className)))
                    .append(td(esc(r.methodName)))
                    .append(td(esc(r.status)))
                    .append(td(Long.toString(r.durationMs)))
                    .append(td(esc(r.reason)))
                    .append("</tr>");
        }

        sb.append("</tbody></table>");
        sb.append("</body></html>");
        return sb.toString();
    }

    // ------------------------ helpers ------------------------

    private static class Row {
        String testCase;
        String className;
        String methodName;
        String status;
        long durationMs;
        long startMs;
        String reason;
    }

    private static class Totals {
        int total;
        int pass;
        int fail;
        int skip;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static String nvl(String s) {
        return (s == null) ? "" : s;
    }

    private static String esc(String s) {
        if (s == null) return "";
        String out = s.replace("&", "&amp;");
        out = out.replace("<", "&lt;");
        out = out.replace(">", "&gt;");
        out = out.replace("\"", "&quot;");
        return out;
    }

    private static String td(String v) {
        return "<td>" + v + "</td>";
    }
}
