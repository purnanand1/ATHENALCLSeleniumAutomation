
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.*; // DO NOT import java.util.NoSuchElementException
// Use Selenium's NoSuchElementException where required

public class NewLCLFullCode2026 {

    // -----------------------------
    // Section enum
    // -----------------------------
    enum ChargeSection {
        OCEAN,
        ORIGIN,
        DESTINATION
    }

    // -----------------------------
    // Data model
    // -----------------------------
    static class CombinedRecord {
        final int srNo;
        final ChargeSection section;      // Section included
        final List<String> pricingRow;
        final LinkedHashMap<String, String> chargeMap;

        CombinedRecord(int srNo,
                       ChargeSection section,
                       List<String> pricingRow,
                       LinkedHashMap<String, String> chargeMap) {
            this.srNo = srNo;
            this.section = section;
            this.pricingRow = pricingRow;
            this.chargeMap = chargeMap;
        }
    }

    // =============================
    // MAIN
    // =============================
    public static void main(String[] args) throws InterruptedException, IOException {

        // Prefer Selenium Manager (Selenium 4.6+) or WebDriverManager instead of hardcoding.
        // Keeping your current path to minimize change:
        System.setProperty("webdriver.chrome.driver",
                "C:\\Users\\PTH174\\OneDrive - Maersk Group\\personal data\\Selenium\\chromedriver.exe");

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*");

        WebDriver driver = new ChromeDriver(options);
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(12));

        // Prefer small implicit wait; use explicit waits for dynamic elements.
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(0));
        driver.manage().window().maximize();
        driver.get("https://pricing-preprod.maersk.com/lcl");

        // ---------------- LOGIN ----------------
        Thread.sleep(2000);
        driver.findElement(By.id("i0116"))
                .sendKeys("pricing.preprod.Test.01@maersk.onmicrosoft.com");
        driver.findElement(By.id("idSIButton9")).click();

        Thread.sleep(2000);
        driver.findElement(By.id("i0118")).sendKeys("97e/e0KzGmstp/Ep");
        driver.findElement(By.id("idSIButton9")).click();

        Thread.sleep(2000);
        driver.findElement(By.id("KmsiCheckboxField")).click();
        driver.findElement(By.id("idSIButton9")).click();

        // Wait for app landing readiness, if there is a loader customize the selector below
        Thread.sleep(6000);

        // -------------- NAVIGATION --------------
        // Make clickable wait (adjust selector as needed)
        WebElement tile = wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("(//div[contains(@class,'KAsvU')])[3]")));
        tile.click();

        // Optional wait for table area to be ready
        Thread.sleep(2000);

        // -------------- DATA HOLDERS --------------
        List<String> pricingHeaders = null;
        int srCounter = 1;

        Map<ChargeSection, LinkedHashSet<String>> sectionHeaders = new EnumMap<>(ChargeSection.class);
        Map<ChargeSection, List<CombinedRecord>> sectionRecords = new EnumMap<>(ChargeSection.class);

        for (ChargeSection s : ChargeSection.values()) {
            sectionHeaders.put(s, new LinkedHashSet<>());
            sectionRecords.put(s, new ArrayList<>());
        }

        List<CombinedRecord> mixedRecords = new ArrayList<>();
        LinkedHashSet<String> mixedHeaders = new LinkedHashSet<>();

        // -------------- PAGINATION --------------
        while (true) {

            if (pricingHeaders == null) {
                // Wait table header presence before reading headers
                wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//table[contains(@class,'table-wrapper')]//thead")));
                pricingHeaders = readPricingHeaders(driver);
            }

            // ❌ Wrong earlier: switch (srCounter = capture...) {}
            // ✅ Correct: just assign
            srCounter = capturePricingAndCharges(
                    driver,
                    wait,
                    srCounter,
                    sectionRecords,
                    sectionHeaders,
                    mixedRecords,
                    mixedHeaders
            );

            if (!goToNextPage(driver)) break;
            Thread.sleep(1500);
        }

        // -------------- WRITE FILES --------------
        writeSectionFile(
                "combined_ocean.xlsx",
                "Ocean_Combined",
                pricingHeaders,
                sectionHeaders.get(ChargeSection.OCEAN),
                sectionRecords.get(ChargeSection.OCEAN)
        );

        writeSectionFile(
                "combined_origin.xlsx",
                "Origin_Combined",
                pricingHeaders,
                sectionHeaders.get(ChargeSection.ORIGIN),
                sectionRecords.get(ChargeSection.ORIGIN)
        );

        writeSectionFile(
                "combined_destination.xlsx",
                "Destination_Combined",
                pricingHeaders,
                sectionHeaders.get(ChargeSection.DESTINATION),
                sectionRecords.get(ChargeSection.DESTINATION)
        );

        ExcelUtils.writeRows(
                "combined_all_sections.xlsx",
                "Combined_All",
                buildFinalRowsWithSection(pricingHeaders, mixedHeaders, mixedRecords)
        );

        System.out.println("✅ All files written successfully");
        driver.quit();
    }

    // ============================================================
    // CAPTURE CORE
    // ============================================================
    private static int capturePricingAndCharges(
            WebDriver driver,
            WebDriverWait wait,
            int srCounter,
            Map<ChargeSection, List<CombinedRecord>> sectionRecords,
            Map<ChargeSection, LinkedHashSet<String>> sectionHeaders,
            List<CombinedRecord> mixedRecords,
            LinkedHashSet<String> mixedHeaders
    ) throws InterruptedException {

        // If content is inside iframe, uncomment and specify:
        // driver.switchTo().frame(driver.findElement(By.cssSelector("iframe#yourFrameId")));

        WebElement table = wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//table[contains(@class,'table-wrapper')]")));
        List<WebElement> rows = table.findElements(By.xpath(".//tbody/tr"));

        for (WebElement pricingRow : rows) {
            // Scroll into view in case of virtualized table
            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].scrollIntoView({block:'center'});", pricingRow);

            int srNo = srCounter++;
            List<String> pricingData = readRow(pricingRow);

            // Wait for nested expand cell under this row
            By expandCell = By.xpath(".//td[contains(@class,'expand')]");
            WebElement expand;
            try {
                expand = wait.until(ExpectedConditions.presenceOfNestedElementLocatedBy(pricingRow, expandCell));
            } catch (TimeoutException te) {
                // Expand cell not present for this row – skip gracefully
                continue;
            }

            // Try clickable; fallback JS click if needed
            try {
                wait.until(ExpectedConditions.elementToBeClickable(expand)).click();
            } catch (Exception e) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", expand);
            }
            Thread.sleep(600);

            scrapeSection(driver, wait, "ocean-header",
                    ChargeSection.OCEAN, srNo, pricingData,
                    sectionRecords, sectionHeaders, mixedRecords, mixedHeaders);

            scrapeSection(driver, wait, "origin-header",
                    ChargeSection.ORIGIN, srNo, pricingData,
                    sectionRecords, sectionHeaders, mixedRecords, mixedHeaders);

            scrapeSection(driver, wait, "destination-header",
                    ChargeSection.DESTINATION, srNo, pricingData,
                    sectionRecords, sectionHeaders, mixedRecords, mixedHeaders);

            // Collapse row back if UI supports it
            try {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", expand);
            } catch (Exception ignored) {
            }
        }
        return srCounter;
    }

    private static void scrapeSection(
            WebDriver driver,
            WebDriverWait wait,
            String headerClass,
            ChargeSection section,
            int srNo,
            List<String> pricingData,
            Map<ChargeSection, List<CombinedRecord>> sectionRecords,
            Map<ChargeSection, LinkedHashSet<String>> sectionHeaders,
            List<CombinedRecord> mixedRecords,
            LinkedHashSet<String> mixedHeaders
    ) {
        try {
            WebElement header = wait.until(ExpectedConditions.presenceOfElementLocated(
                    By.xpath("//div[contains(@class,'" + headerClass + "')]")));

            // Click to expand/collapse (some UIs open by default; click is idempotent)
            try {
                wait.until(ExpectedConditions.elementToBeClickable(header)).click();
            } catch (Exception e) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", header);
            }

            WebElement table = wait.until(ExpectedConditions.presenceOfNestedElementLocatedBy(
                    header, By.xpath("./following-sibling::div//table")));

            List<String> localHeaders = readHeaders(table);
            sectionHeaders.get(section).addAll(localHeaders);
            mixedHeaders.addAll(localHeaders);

            List<WebElement> bodyRows = table.findElements(By.xpath(".//tbody/tr"));
            for (WebElement tr : bodyRows) {

                LinkedHashMap<String, String> chargeMap = new LinkedHashMap<>();
                List<WebElement> tds = tr.findElements(By.xpath(".//td"));

                for (int i = 0; i < localHeaders.size(); i++) {
                    chargeMap.put(
                            localHeaders.get(i),
                            i < tds.size() ? tds.get(i).getText().trim() : ""
                    );
                }

                CombinedRecord rec = new CombinedRecord(srNo, section, pricingData, chargeMap);
                sectionRecords.get(section).add(rec);
                mixedRecords.add(rec);
            }
        } catch (org.openqa.selenium.NoSuchElementException | TimeoutException ignored) {
            // Section not available for this row – skip
        }
    }

    // ============================================================
    // BUILDERS
    // ============================================================
    private static List<List<String>> buildFinalRowsWithSection(
            List<String> pricingHeaders,
            LinkedHashSet<String> chargeHeaders,
            List<CombinedRecord> records) {

        List<List<String>> rows = new ArrayList<>();
        List<String> header = new ArrayList<>();

        header.add("SR_NO");
        header.add("SECTION");
        header.addAll(pricingHeaders);
        header.addAll(chargeHeaders);
        rows.add(header);

        for (CombinedRecord r : records) {
            List<String> row = new ArrayList<>();
            row.add(String.valueOf(r.srNo));
            row.add(r.section.name());
            row.addAll(r.pricingRow);
            for (String h : chargeHeaders) {
                row.add(r.chargeMap.getOrDefault(h, ""));
            }
            rows.add(row);
        }
        return rows;
    }

    private static List<List<String>> buildFinalRows(
            List<String> pricingHeaders,
            LinkedHashSet<String> chargeHeaders,
            List<CombinedRecord> records) {

        List<List<String>> rows = new ArrayList<>();
        List<String> header = new ArrayList<>();

        header.add("SR_NO");
        header.addAll(pricingHeaders);
        header.addAll(chargeHeaders);
        rows.add(header);

        for (CombinedRecord r : records) {
            List<String> row = new ArrayList<>();
            row.add(String.valueOf(r.srNo));
            row.addAll(r.pricingRow);
            for (String h : chargeHeaders) {
                row.add(r.chargeMap.getOrDefault(h, ""));
            }
            rows.add(row);
        }
        return rows;
    }

    // ============================================================
    // HELPERS
    // ============================================================
    private static List<String> readPricingHeaders(WebDriver driver) {
        List<String> headers = new ArrayList<>();
        for (WebElement th : driver.findElements(By.xpath("//table[contains(@class,'table-wrapper')]//thead/tr/th"))) {
            headers.add(th.getText().trim());
        }
        return headers;
    }

    private static List<String> readHeaders(WebElement table) {
        List<String> headers = new ArrayList<>();
        for (WebElement th : table.findElements(By.xpath(".//thead/tr/th"))) {
            headers.add(th.getText().trim());
        }
        return headers;
    }

    private static List<String> readRow(WebElement row) {
        List<String> data = new ArrayList<>();
        for (WebElement td : row.findElements(By.xpath(".//td"))) {
            data.add(td.getText().trim());
        }
        return data;
    }

    private static boolean goToNextPage(WebDriver driver) {
        try {
            WebElement next = driver.findElement(By.xpath("//button[@aria-label='Next Page' and not(@disabled)]"));
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", next);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ============================================================
    // EXCEL UTILS
    // ============================================================
    public static class ExcelUtils {
        public static void writeRows(
                String file,
                String sheetName,
                List<List<String>> rows) throws IOException {

            try (Workbook workbook = new XSSFWorkbook();
                 FileOutputStream out = new FileOutputStream(file)) {

                Sheet sheet = workbook.createSheet(sheetName);
                int r = 0;

                for (List<String> rowData : rows) {
                    Row row = sheet.createRow(r++);
                    for (int c = 0; c < rowData.size(); c++) {
                        Cell cell = row.createCell(c);
                        cell.setCellValue(rowData.get(c));
                    }
                }
                workbook.write(out);
            }
        }
    }

    private static void writeSectionFile(
            String file,
            String sheetName,
            List<String> pricingHeaders,
            LinkedHashSet<String> chargeHeaders,
            List<CombinedRecord> records) throws IOException {

        ExcelUtils.writeRows(
                file,
                sheetName,
                buildFinalRows(pricingHeaders, chargeHeaders, records)
        );
        System.out.println("✅ Written: " + file);
    }
}

