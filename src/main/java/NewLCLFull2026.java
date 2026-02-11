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

    import java.io.File;
    import java.io.FileOutputStream;
    import java.io.IOException;
    import java.time.Duration;
    import java.util.*;
    import java.util.List;
    import java.util.NoSuchElementException;

    public class NewLCLFull2026 {

        // -----------------------------
        // Paths for output & reference (EDIT these to your local paths)
        // -----------------------------
        private static final String OUTPUT_DIR = "C:\\Users\\PTH174\\Downloads\\LCL_Out\\";
        private static final String GENERATED_OCEAN_FILE = OUTPUT_DIR + "combined_ocean.xlsx";
        private static final String GENERATED_ORIGIN_FILE = OUTPUT_DIR + "combined_origin.xlsx";
        private static final String GENERATED_DEST_FILE   = OUTPUT_DIR + "combined_destination.xlsx";

        private static final String GENERATED_OCEAN_SHEET  = "Ocean_Combined";
        private static final String GENERATED_ORIGIN_SHEET = "Origin_Combined";
        private static final String GENERATED_DEST_SHEET   = "Destination_Combined";

        // Reference for comparison (EDIT file path if needed)
        private static final String REFERENCE_FILE        = "C:\\Users\\PTH174\\Downloads\\STAFSJO VALVES AB 2026 H1 SRT.xlsx";
        private static final String REF_SHEET_OCEAN       = "Freight";
        private static final String REF_SHEET_ORIGIN      = "Origin";
        private static final String REF_SHEET_DESTINATION = "Destination";

        // -----------------------------
        // Section enum to separate outputs
        // -----------------------------
        enum ChargeSection {
            OCEAN,
            ORIGIN,
            DESTINATION
        }

        // -----------------------------
        // Model: one flattened record
        // -----------------------------
        static class CombinedRecord {
            final ChargeSection section;                  // OCEAN/ORIGIN/DESTINATION
            final List<String> pricingRow;                // aligned with pricingHeaders
            final LinkedHashMap<String, String> chargeMap; // header -> value

            CombinedRecord(ChargeSection section, List<String> pricingRow, LinkedHashMap<String, String> chargeMap) {
                this.section = section;
                this.pricingRow = pricingRow;
                this.chargeMap  = chargeMap;
            }
        }

        public static void main(String[] args) throws InterruptedException, IOException {

            // Ensure output directory exists
            new File(OUTPUT_DIR).mkdirs();

            System.setProperty("webdriver.chrome.driver",
                    "C:\\Users\\PTH174\\OneDrive - Maersk Group\\personal data\\Selenium\\chromedriver.exe");

            ChromeOptions options = new ChromeOptions();
            options.addArguments("--remote-allow-origins=*");
            WebDriver driver = new ChromeDriver(options);

            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
            driver.manage().window().maximize();
            driver.get("https://pricing-preprod.maersk.com/lcl");

            // -----------------------------
            // Login (kept as-is)
            // -----------------------------
            Thread.sleep(2000);
            driver.findElement(By.id("i0116")).sendKeys("Pricing.PreProd.Test.01@maersk.onmicrosoft.com");
            Thread.sleep(2000);
            driver.findElement(By.id("idSIButton9")).click();
            Thread.sleep(2000);
            driver.findElement(By.id("i0118")).sendKeys("%W2&mofmOm1i0bgW"); // consider storing secrets securely
            Thread.sleep(2000);
            driver.findElement(By.id("idSIButton9")).click();
            Thread.sleep(2000);
            driver.findElement(By.id("KmsiCheckboxField")).click();
            Thread.sleep(2000);
            driver.findElement(By.xpath("//input[@class='win-button button_primary high-contrast-overrides button ext-button primary ext-primary']")).click();

            // -----------------------------
            // Navigate to contract rate tab
            // -----------------------------
            Thread.sleep(5000);
            driver.findElement(By.xpath("(//div[contains(@class,'KAsvU')])[3]")).click();
            Thread.sleep(5000);

            // -----------------------------
            // Apply filter: Customer = LCL-TEST1 (kept as-is)
            // -----------------------------
            WebElement dropdownContainer = driver.findElement(By.xpath("(//div[@class='MultiSelect__input-container css-19bb58m'])[5]"));
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
            wait.until(ExpectedConditions.elementToBeClickable(dropdownContainer)).click();

            WebElement inputElement = dropdownContainer.findElement(By.tagName("input"));
            String valueToSelect = "LCL-TEST1";
            inputElement.sendKeys(valueToSelect);
            Thread.sleep(5000);

            WebElement dropdownMenu = driver.findElement(By.id("react-select-6-listbox"));
            List<WebElement> optionslist = dropdownMenu.findElements(By.className("MultiSelect__option"));
            for (WebElement option : optionslist) {
                if (option.getText().trim().equals(valueToSelect)) {
                    option.click();
                    break;
                }
            }

            Thread.sleep(2000);

            // -----------------------------
            // Date selection (kept as-is)
            // -----------------------------
            String date = "11";
            String month = "06";
            String year = "2028";

            WebElement calendarBtn = driver.findElement(By.xpath("//mc-input[@id='validity']")).getShadowRoot()
                    .findElement(By.cssSelector(".affix.type-suffix")).getShadowRoot()
                    .findElement(By.cssSelector("#mi-calendar"));
            calendarBtn.click();
            Thread.sleep(5000);

            WebElement yearDropdown = driver.findElement(By.xpath("//button[@value='2026']"));
            yearDropdown.click();

            // select year
            while (true) {
                List<WebElement> yearElements = driver.findElements(By.xpath(
                        "//div[contains(@class, 'react-datepicker__year-text') and (contains(@class, '--selected') or contains(@class, '--today') or @tabindex='-1') and text()='" + year + "']"));
                if (!yearElements.isEmpty()) {
                    yearElements.get(0).click();
                    break;
                } else {
                    WebElement firstYearElement = driver.findElement(By.xpath("(//div[@class='react-datepicker__year-text'])[1]"));
                    int firstYear = Integer.parseInt(firstYearElement.getText());
                    if (Integer.parseInt(year) < firstYear) {
                        driver.findElement(By.xpath("//i[contains(@class,'mi-double-chevron-left')]")).click();
                    } else {
                        driver.findElement(By.xpath("//i[contains(@class,'mi-double-chevron-right')]")).click();
                    }
                    Thread.sleep(2000);
                }
            }

            Thread.sleep(2000);

            String[] monthNames = {"January","February","March","April","May","June",
                    "July","August","September","October","November","December"};
            String monthName = monthNames[Integer.parseInt(month) - 1];

            WebElement monthElement = driver.findElement(By.xpath("//div[@aria-label='Choose " + monthName + " " + year + "']"));
            monthElement.click();

            driver.findElement(By.xpath("//div[contains(@aria-label, '" + date + "') and contains(@class, 'react-datepicker__day')]")).click();
            Thread.sleep(2000);

            driver.findElement(By.id("Search")).click();
            Thread.sleep(2000);

            // -----------------------------
            // FINAL DATA HOLDERS (separated per section)
            // -----------------------------
            List<String> pricingHeaders = null; // captured once

            Map<ChargeSection, LinkedHashSet<String>> masterHeaders = new EnumMap<>(ChargeSection.class);
            Map<ChargeSection, List<CombinedRecord>> sectionRecords = new EnumMap<>(ChargeSection.class);
            for (ChargeSection s : ChargeSection.values()) {
                masterHeaders.put(s, new LinkedHashSet<>());
                sectionRecords.put(s, new ArrayList<>());
            }

            // -----------------------------
            // Pagination loop
            // -----------------------------
            int currentPage = 1;
            while (true) {
                System.out.println("Scraping page " + currentPage);
                capturePricingAndCharges(driver, wait, sectionRecords, masterHeaders);

                // set pricing headers after first page
                if (pricingHeaders == null) {
                    pricingHeaders = readPricingHeaders(driver);
                }

                // Navigate to next page if available
                if (!goToNextPage(driver)) {
                    break;
                }
                currentPage++;
                Thread.sleep(1500);
            }

            // -----------------------------
            // Write Ocean + Compare with Freight
            // -----------------------------
            writeSectionFile(
                    GENERATED_OCEAN_FILE,
                    GENERATED_OCEAN_SHEET,
                    pricingHeaders,
                    masterHeaders.get(ChargeSection.OCEAN),
                    sectionRecords.get(ChargeSection.OCEAN)
            );
            runCompare(GENERATED_OCEAN_FILE, GENERATED_OCEAN_SHEET, REFERENCE_FILE, REF_SHEET_OCEAN, OUTPUT_DIR);

            // -----------------------------
            // Write Origin + Compare with Origin
            // -----------------------------
            writeSectionFile(
                    GENERATED_ORIGIN_FILE,
                    GENERATED_ORIGIN_SHEET,
                    pricingHeaders,
                    masterHeaders.get(ChargeSection.ORIGIN),
                    sectionRecords.get(ChargeSection.ORIGIN)
            );
            runCompare(GENERATED_ORIGIN_FILE, GENERATED_ORIGIN_SHEET, REFERENCE_FILE, REF_SHEET_ORIGIN, OUTPUT_DIR);

            // -----------------------------
            // Write Destination + Compare with Destination
            // -----------------------------
            writeSectionFile(
                    GENERATED_DEST_FILE,
                    GENERATED_DEST_SHEET,
                    pricingHeaders,
                    masterHeaders.get(ChargeSection.DESTINATION),
                    sectionRecords.get(ChargeSection.DESTINATION)
            );
            runCompare(GENERATED_DEST_FILE, GENERATED_DEST_SHEET, REFERENCE_FILE, REF_SHEET_DESTINATION, OUTPUT_DIR);

            System.out.println("✅ All files written & compared successfully.");
            driver.quit();
        }

        // ============================================================
        // Helper to trigger Campareclass with proper args
        // ============================================================
        private static void runCompare(
                String generatedFile,
                String generatedSheet,
                String referenceFile,
                String referenceSheet,
                String outputDir
        ) {
            try {
                String[] compareArgs = {
                        generatedFile,        // generated file
                        generatedSheet,       // generated sheet
                        referenceFile,        // reference file
                        referenceSheet,       // reference sheet (varies by section)
                        outputDir             // output directory for CSVs
                };
                System.out.println("▶ Comparing: " + generatedSheet + " → Reference[" + referenceSheet + "]");
                Campareclass.main(compareArgs);
                System.out.println("✓ Comparison done for: " + generatedSheet);
            } catch (Exception e) {
                System.err.println("Comparison failed for " + generatedSheet + ": " + e.getMessage());
                e.printStackTrace();
            }
        }

        // ============================================================
        // Read pricing table headers once
        // ============================================================
        private static List<String> readPricingHeaders(WebDriver driver) {
            WebElement table = driver.findElement(By.xpath("//table[contains(@class,'table-wrapper')]"));
            List<WebElement> ths = table.findElements(By.xpath(".//thead/tr/th"));
            List<String> headers = new ArrayList<>();
            for (WebElement th : ths) headers.add(th.getText());
            return headers;
        }

        // ============================================================
        // Capture pricing rows + expand + capture charges for OCEAN/ORIGIN/DESTINATION
        // ============================================================
        public static void capturePricingAndCharges(
                WebDriver driver,
                WebDriverWait wait,
                Map<ChargeSection, List<CombinedRecord>> sectionRecords,
                Map<ChargeSection, LinkedHashSet<String>> masterHeaders
        ) throws InterruptedException {

            WebElement table = driver.findElement(By.xpath("//table[contains(@class,'table-wrapper')]"));
            List<WebElement> bodyRows = table.findElements(By.xpath(".//tbody/tr"));
            if (bodyRows.isEmpty()) return;

            for (WebElement pricingRow : bodyRows) {
                // 1) capture pricing cells (as-is order)
                List<String> pricingData = new ArrayList<>();
                List<WebElement> pricingCells = pricingRow.findElements(By.xpath(".//td"));
                for (WebElement td : pricingCells) {
                    pricingData.add(td.getText());
                }

                // 2) expand the row (if an expand cell exists)
                WebElement expandCell = null;
                try {
                    expandCell = pricingRow.findElement(By.xpath(".//td[contains(@class,'expand')]"));
                } catch (NoSuchElementException ignored) {}

                if (expandCell != null) {
                    ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", expandCell);
                    expandCell.click();
                    Thread.sleep(800);

                    // 3) capture each section (Oceans, Origin, Destination)
                    captureSection(driver, wait, "ocean-header",       ChargeSection.OCEAN,       pricingData, sectionRecords, masterHeaders);
                    captureSection(driver, wait, "origin-header",      ChargeSection.ORIGIN,      pricingData, sectionRecords, masterHeaders);
                    captureSection(driver, wait, "destination-header", ChargeSection.DESTINATION, pricingData, sectionRecords, masterHeaders);

                    // collapse back
                    expandCell.click();
                    Thread.sleep(400);
                }
            }
        }

        // capture a sub-table under a section header class fragment
        private static void captureSection(
                WebDriver driver,
                WebDriverWait wait,
                String sectionClassFragment,
                ChargeSection section,
                List<String> pricingData,
                Map<ChargeSection, List<CombinedRecord>> sectionRecords,
                Map<ChargeSection, LinkedHashSet<String>> masterHeaders
        ) {

            try {
                WebElement header = driver.findElement(By.xpath("//div[contains(@class,'" + sectionClassFragment + "')]"));
                ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", header);
                wait.until(ExpectedConditions.elementToBeClickable(header)).click();

                WebElement subTable = header.findElement(By.xpath("./following-sibling::div//table[contains(@class,'table-wrapper')]"));

                // 1) fetch sub-headers (union into section master header set)
                List<WebElement> subThs = subTable.findElements(By.xpath(".//thead/tr/th"));
                List<String> localSubHeaders = new ArrayList<>();
                for (WebElement th : subThs) {
                    String h = th.getText();
                    localSubHeaders.add(h);
                    masterHeaders.get(section).add(h); // union per section
                }

                // 2) fetch rows
                List<WebElement> subRows = subTable.findElements(By.xpath(".//tbody/tr"));
                for (WebElement subRow : subRows) {
                    List<WebElement> subTds = subRow.findElements(By.xpath(".//td"));

                    // Map this subrow by header name
                    LinkedHashMap<String, String> chargeMap = new LinkedHashMap<>();
                    for (int i = 0; i < localSubHeaders.size(); i++) {
                        String key = localSubHeaders.get(i);
                        String val = (i < subTds.size()) ? subTds.get(i).getText() : "";
                        chargeMap.put(key, val);
                    }

                    sectionRecords.get(section).add(
                            new CombinedRecord(section, new ArrayList<>(pricingData), chargeMap)
                    );
                }
            } catch (NoSuchElementException | org.openqa.selenium.TimeoutException e) {
                System.out.println("No section found or no rows for: " + sectionClassFragment);
            }
        }

        // ============================================================
        // Build final 2D data: [headers] + rows aligned to master header sets
        // ============================================================
        private static List<List<String>> buildFinalRows(
                List<String> pricingHeaders,
                LinkedHashSet<String> masterChargeHeaderSet,
                List<CombinedRecord> records
        ) {
            if (pricingHeaders == null) pricingHeaders = new ArrayList<>();

            List<String> chargeHeaders = new ArrayList<>(masterChargeHeaderSet);

            // final header row
            List<String> finalHeader = new ArrayList<>();
            finalHeader.addAll(pricingHeaders);
            finalHeader.addAll(chargeHeaders);

            List<List<String>> finalRows = new ArrayList<>();
            finalRows.add(finalHeader);

            // each record → row
            for (CombinedRecord rec : records) {
                List<String> row = new ArrayList<>();
                // pricing
                row.addAll(rec.pricingRow);
                // charges aligned to master headers
                for (String ch : chargeHeaders) {
                    row.add(rec.chargeMap.getOrDefault(ch, ""));
                }
                finalRows.add(row);
            }
            return finalRows;
        }

        // ============================================================
        // Next page navigation (adjust to your DOM if needed)
        // ============================================================
        private static boolean goToNextPage(WebDriver driver) {
            // Try common patterns. Replace with your real selector if needed.
            List<WebElement> nextById = driver.findElements(By.id("pagination-button-2"));
            if (!nextById.isEmpty()) {
                WebElement el = nextById.get(0);
                try {
                    if (el.isEnabled()) {
                        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", el);
                        el.click();
                        return true;
                    }
                } catch (Exception ignored) {}
            }

            // fallback: aria-label="Next Page"
            List<WebElement> nextByAria = driver.findElements(By.xpath("//button[@aria-label='Next Page' and not(@disabled)]"));
            if (!nextByAria.isEmpty()) {
                try {
                    WebElement el = nextByAria.get(0);
                    ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", el);
                    el.click();
                    return true;
                } catch (Exception ignored) {}
            }
            return false;
        }

        // ============================================================
        // Excel Utils: write rows to Excel
        // ============================================================
        public static class ExcelUtils {
            public static void writeRows(String filePath, String sheetName, List<List<String>> rows) throws IOException {
                try (Workbook workbook = new XSSFWorkbook();
                     FileOutputStream fileOut = new FileOutputStream(filePath)) {
                    Sheet sheet = workbook.createSheet(sheetName);

                    int r = 0;
                    for (List<String> rowData : rows) {
                        Row row = sheet.createRow(r++);
                        for (int c = 0; c < rowData.size(); c++) {
                            Cell cell = row.createCell(c);
                            cell.setCellValue(rowData.get(c));
                        }
                    }
                    workbook.write(fileOut);
                }
            }
        }

        // ============================================================
        // Write helper per section
        // ============================================================
        private static void writeSectionFile(
                String filePath,
                String sheetName,
                List<String> pricingHeaders,
                LinkedHashSet<String> chargeHeaders,
                List<CombinedRecord> records
        ) throws IOException {

            List<List<String>> rows = buildFinalRows(pricingHeaders, chargeHeaders, records);
            ExcelUtils.writeRows(filePath, sheetName, rows);
            System.out.println("✅ Written: " + filePath);
        }
    }