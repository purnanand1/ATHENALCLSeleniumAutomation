package dataprovider;


import com.maersk.lcl.models.TestConfig;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;

public class ExcelPOJOReader {

    public static Object[][] readAll(String filePath, String sheetName) {
        List<TestConfig> rows = new ArrayList<TestConfig>();

        try (FileInputStream fis = new FileInputStream(filePath);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheet(sheetName);
            if (sheet == null) {
                throw new RuntimeException("Sheet not found: " + sheetName);
            }

            int lastRow = sheet.getLastRowNum();
            for (int r = 1; r <= lastRow; r++) {  // skip header row (0)
                Row row = sheet.getRow(r);
                if (row == null) continue;
                if (isCellBlank(row.getCell(0))) continue; // blank case no

                TestConfig cfg = toConfig(row);
                rows.add(cfg);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to read Excel: " + e.getMessage(), e);
        }

        Object[][] data = new Object[rows.size()][1];
        for (int i = 0; i < rows.size(); i++) data[i][0] = rows.get(i);
        return data;
    }

    public static TestConfig getByCaseNo(String filePath, String sheetName, String caseNo) {
        try (FileInputStream fis = new FileInputStream(filePath);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheet(sheetName);
            if (sheet == null) {
                throw new RuntimeException("Sheet not found: " + sheetName);
            }

            int lastRow = sheet.getLastRowNum();
            for (int r = 1; r <= lastRow; r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                String excelCaseNo = getText(row.getCell(0));
                if (excelCaseNo != null && excelCaseNo.trim().equals(caseNo)) {
                    return toConfig(row);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to read Excel: " + e.getMessage(), e);
        }
        return null;
    }

    // --- Helpers ---

    private static TestConfig toConfig(Row row) {
        TestConfig cfg = new TestConfig();

        cfg.testCaseNo   = getText(row.getCell(0));
        cfg.testCaseName = getText(row.getCell(1));

        // Excel: col2 = KEY_COLS, col3 = COMPARE COLUMNS
        List<String> keyCols      = convertToList(getText(row.getCell(2)));
        List<String> compareCols  = convertToList(getText(row.getCell(3)));

        // Populate requested UPPER_SNAKE_CASE fields
        cfg.KEY_COLS = keyCols;
        cfg.COMPARE_COLUMNS = compareCols;

        // Also populate camelCase mirrors (optional, if some code still uses them)
        cfg.keyColumns = keyCols;
        cfg.compareColumns = compareCols;

        return cfg;
    }

    private static List<String> convertToList(String raw) {
        List<String> out = new ArrayList<String>();
        if (raw == null) return out;

        String cleaned = sanitize(raw);
        String[] parts = cleaned.split("[,;]");

        for (String p : parts) {
            String s = p.trim();
            if (s.isEmpty()) continue;

            // Strip surrounding quotes once if present
            if ((s.startsWith("\"") && s.endsWith("\"")) || (s.startsWith("'") && s.endsWith("'"))) {
                s = s.substring(1, s.length() - 1);
                s = s.trim();
            }

            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    private static String sanitize(String s) {
        if (s == null) return "";

        // Replace common artifacts/newlines; keep it simple and safe.
        String out = s.replace("\r", " ")
                .replace("\n", " ")
                .replace("_x000D_", " ")
                .replace("“", "\"")
                .replace("”", "\"")
                .replace("’", "'");

        // Collapse multiple spaces
        while (out.contains("  ")) out = out.replace("  ", " ");

        // Trim footer like "Classification: Internal" if present
        int idx = out.toLowerCase().indexOf("classification:");
        if (idx >= 0) out = out.substring(0, idx);

        return out.trim();
    }

    private static boolean isCellBlank(Cell cell) {
        String t = getText(cell);
        return t == null || t.trim().isEmpty();
    }

    private static String getText(Cell cell) {
        if (cell == null) return "";
        DataFormatter fmt = new DataFormatter();
        return fmt.formatCellValue(cell);
    }
}
