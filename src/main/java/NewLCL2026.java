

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
        import java.util.*;
        import java.util.List;
import java.util.NoSuchElementException;

public class NewLCL2026 {

    // -----------------------------
    // Model: one flattened record
    // -----------------------------
    static class CombinedRecord {
        final List<String> pricingRow;          // aligned with pricingHeaders
        final LinkedHashMap<String, String> chargeMap; // header -> value

        CombinedRecord(List<String> pricingRow, LinkedHashMap<String, String> chargeMap) {
            this.pricingRow = pricingRow;
            this.chargeMap  = chargeMap;
        }
    }

    public static void main(String[] args) throws InterruptedException, IOException {

        System.setProperty("webdriver.chrome.driver",
                "C:\\Users\\PTH174\\OneDrive - Maersk Group\\personal data\\Selenium\\chromedriver.exe");

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*"); // helpful in some enterprise setups
        WebDriver driver = new ChromeDriver(options);

        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
        driver.manage().window().maximize();
        driver.get("https://pricing-preprod.maersk.com/lcl");

        // -----------------------------
        // Login (kept as-is)
        // -----------------------------
        Thread.sleep(2000);
        driver.findElement(By.id("i0116")).sendKeys("pricing.preprod.Test.01@maersk.onmicrosoft.com");
        Thread.sleep(2000);
        driver.findElement(By.id("idSIButton9")).click();
        Thread.sleep(2000);
        driver.findElement(By.id("i0118")).sendKeys("97e/e0KzGmstp/Ep");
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
        // FINAL DATA HOLDERS
        // -----------------------------
        List<String> pricingHeaders = null;                         // captured once
        LinkedHashSet<String> masterChargeHeaderSet = new LinkedHashSet<>(); // union of all charge headers
        List<CombinedRecord> combinedRecords = new ArrayList<>();   // pricing + charge map

        // -----------------------------
        // Pagination loop
        // -----------------------------
        int currentPage = 1;
        while (true) {
            System.out.println("Scraping page " + currentPage);
            capturePricingAndCharges(driver, wait, pricingHeaders == null, combinedRecords, masterChargeHeaderSet);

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
        // Build final rows (headers + data)
        // -----------------------------
        String combinedFilePath = "combined_data.xlsx";
        String combinedSheetName = "Combined_Data";

        List<List<String>> finalRows = buildFinalRows(pricingHeaders, masterChargeHeaderSet, combinedRecords);

        // write to Excel
        ExcelUtils.writeRows(combinedFilePath, combinedSheetName, finalRows);
        System.out.println("✅ Combined data written to: " + combinedFilePath);

        // -----------------------------
        // (Optional) Compare with reference
        // -----------------------------
        // Make sure your Combinedclass.getData() normalizes "Lane ID" vs "LaneID" headers
        compareResults(combinedFilePath, "C:\\Users\\PTH174\\Downloads\\STAFSJO VALVES AB 2026 H1 SRT.xlsx");

        driver.quit();
    }

    // ============================================================
    // NEW: Read pricing table headers once
    // ============================================================
    private static List<String> readPricingHeaders(WebDriver driver) {
        WebElement table = driver.findElement(By.xpath("//table[contains(@class,'table-wrapper')]"));
        List<WebElement> ths = table.findElements(By.xpath(".//thead/tr/th"));
        List<String> headers = new ArrayList<>();
        for (WebElement th : ths) headers.add(th.getText());
        return headers;
    }

    // ============================================================
    // NEW: core method – capture pricing rows + expand + capture charges
    // Collects union of subheader columns, builds CombinedRecord items
    // ============================================================
    public static void capturePricingAndCharges(
            WebDriver driver,
            WebDriverWait wait,
            boolean captureHeadersThisPage,
            List<CombinedRecord> combinedRecords,
            LinkedHashSet<String> masterChargeHeaderSet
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
                captureSection(driver, wait, "ocean-header", pricingData, combinedRecords, masterChargeHeaderSet);
                captureSection(driver, wait, "origin-header", pricingData, combinedRecords, masterChargeHeaderSet);
                captureSection(driver, wait, "destination-header", pricingData, combinedRecords, masterChargeHeaderSet);

                // collapse back
                expandCell.click();
                Thread.sleep(400);
            } else {
                // If no subheaders exist, still write one row with empty charge map (optional)
                combinedRecords.add(new CombinedRecord(pricingData, new LinkedHashMap<>()));
            }
        }
    }

    // capture a sub-table under a section header class fragment
    private static void captureSection(
            WebDriver driver,
            WebDriverWait wait,
            String sectionClassFragment,
            List<String> pricingData,
            List<CombinedRecord> combinedRecords,
            LinkedHashSet<String> masterChargeHeaderSet
    ) {

        try {
            WebElement header = driver.findElement(By.xpath("//div[contains(@class,'" + sectionClassFragment + "')]"));
            ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", header);
            wait.until(ExpectedConditions.elementToBeClickable(header)).click();

            WebElement subTable = header.findElement(By.xpath("./following-sibling::div//table[contains(@class,'table-wrapper')]"));

            // 1) fetch sub-headers (union into masterChargeHeaderSet)
            List<WebElement> subThs = subTable.findElements(By.xpath(".//thead/tr/th"));
            List<String> localSubHeaders = new ArrayList<>();
            for (WebElement th : subThs) {
                String h = th.getText();
                localSubHeaders.add(h);
                masterChargeHeaderSet.add(h); // union
            }

            // 2) fetch rows
            List<WebElement> subRows = subTable.findElements(By.xpath(".//tbody/tr"));
            for (WebElement subRow : subRows) {
                List<WebElement> subTds = subRow.findElements(By.xpath(".//td"));

                // Map this subrow by header name, so we can align later with union headers
                LinkedHashMap<String, String> chargeMap = new LinkedHashMap<>();
                for (int i = 0; i < localSubHeaders.size(); i++) {
                    String key = localSubHeaders.get(i);
                    String val = (i < subTds.size()) ? subTds.get(i).getText() : "";
                    chargeMap.put(key, val);
                }

                combinedRecords.add(new CombinedRecord(new ArrayList<>(pricingData), chargeMap));
            }
        } catch (NoSuchElementException | TimeoutException e) {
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
    // Compare helper (uses your Combinedclass)
    // NOTE: Update Combinedclass.getData to handle "LaneID" vs "Lane ID"
    // ============================================================
    public static void compareResults(String generatedFilePath, String referenceFilePath) throws IOException {
        Combinedclass combinedClass = new Combinedclass();

        // Reference sheet name (e.g., "Freight" or "Contracted Rates") – change as per your template
        Map<String, Map<String, String>> refMap = combinedClass.getData(referenceFilePath, "Freight");
        Map<String, Map<String, String>> genMap = combinedClass.getData(generatedFilePath, "Combined_Data");

        String laneId = "1";

        if (!refMap.containsKey(laneId) || !genMap.containsKey(laneId)) {
            System.out.println("LaneID " + laneId + " not found in one or both data maps!");
            return;
        }

        Map<String, String> refRow = refMap.get(laneId);
        Map<String, String> genRow = genMap.get(laneId);

        // Example field compare — adjust keys to your exact headers
        String refOrigin = refRow.getOrDefault("Origin", "");
        String refDestination = refRow.getOrDefault("Destination", "");

        String[] parts = new String[0];
        try {
            parts = combinedClass.getOriginDestination(laneId, genMap);
        } catch (Exception ignored) {}

        if (parts.length == 2) {
            String genOrigin = parts[0];
            String genDestination = parts[1];

            if (Objects.equals(refOrigin, genOrigin) && Objects.equals(refDestination, genDestination)) {
                System.out.println("✅ Values match for LaneID " + laneId);
                System.out.println("Origin: " + genOrigin + " | Destination: " + genDestination);
            } else {
                System.out.println("❌ Mismatch for LaneID " + laneId);
                System.out.println("Ref Origin: " + refOrigin + " | Gen Origin: " + genOrigin);
                System.out.println("Ref Dest  : " + refDestination + " | Gen Dest  : " + genDestination);
            }
        } else {
            System.out.println("Origin & Destination not found or not in expected format for LaneID " + laneId);
        }
    }
}

