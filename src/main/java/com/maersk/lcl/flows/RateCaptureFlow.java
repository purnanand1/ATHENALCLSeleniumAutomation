package com.maersk.lcl.flows;

import com.maersk.lcl.models.ChargeSection;
import com.maersk.lcl.models.CombinedRecord;
import com.maersk.lcl.utils.ExcelUtils;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.IOException;
import java.time.Duration;
import java.util.*;
import java.util.NoSuchElementException;
import java.util.concurrent.TimeUnit;

public class RateCaptureFlow {

    public List<String> pricingHeaders = null;

    public final Map<ChargeSection, LinkedHashSet<String>> masterHeaders = new EnumMap<>(ChargeSection.class);
    public final Map<ChargeSection, List<CombinedRecord>>  sectionRecords = new EnumMap<>(ChargeSection.class);

    private final WebDriver driver;
    private final WebDriverWait wait;

    public RateCaptureFlow(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        for (ChargeSection s : ChargeSection.values()) {
            masterHeaders.put(s, new LinkedHashSet<>());
            sectionRecords.put(s, new ArrayList<>());
        }
    }

    /** Read pricing table headers once */
    public List<String> readPricingHeaders() {
        WebElement table = driver.findElement(By.xpath("//table[contains(@class,'table-wrapper')]"));
        List<WebElement> ths = table.findElements(By.xpath(".//thead/tr/th"));
        List<String> headers = new ArrayList<>();
        for (WebElement th : ths) headers.add(th.getText());
        return headers;
    }

    /** Capture pricing rows + expand + capture charges for OCEAN/ORIGIN/DESTINATION */
    public void capturePricingAndCharges() throws InterruptedException {
        WebElement table = driver.findElement(By.xpath("//table[contains(@class,'table-wrapper')]"));
        List<WebElement> bodyRows = table.findElements(By.xpath(".//tbody/tr"));
        if (bodyRows.isEmpty()) return;

        for (WebElement pricingRow : bodyRows) {
            List<String> pricingData = new ArrayList<>();
            List<WebElement> pricingCells = pricingRow.findElements(By.xpath(".//td"));
            for (WebElement td : pricingCells) {
                pricingData.add(td.getText());
            }

            WebElement expandCell = null;
            try {
                expandCell = pricingRow.findElement(By.xpath(".//td[contains(@class,'expand')]"));
            } catch (NoSuchElementException ignored) {}

            if (expandCell != null) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", expandCell);
                expandCell.click();
                Thread.sleep(800);

                captureSection("ocean-header",       ChargeSection.OCEAN,       pricingData);
                captureSection("origin-header",      ChargeSection.ORIGIN,      pricingData);
                captureSection("destination-header", ChargeSection.DESTINATION, pricingData);

                expandCell.click();
                Thread.sleep(400);
            }
        }
    }

    private void captureSection(String sectionClassFragment,
                                ChargeSection section,
                                List<String> pricingData) {

        try {
            WebElement header = driver.findElement(By.xpath("//div[contains(@class,'" + sectionClassFragment + "')]"));
            ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", header);
            wait.until(ExpectedConditions.elementToBeClickable(header)).click();

            WebElement subTable = header.findElement(By.xpath("./following-sibling::div//table[contains(@class,'table-wrapper')]"));

            // 1) headers
            List<WebElement> subThs = subTable.findElements(By.xpath(".//thead/tr/th"));
            List<String> localSubHeaders = new ArrayList<>();
            for (WebElement th : subThs) {
                String h = th.getText();
                localSubHeaders.add(h);
                masterHeaders.get(section).add(h);
            }

            // 2) rows
            List<WebElement> subRows = subTable.findElements(By.xpath(".//tbody/tr"));
            for (WebElement subRow : subRows) {
                List<WebElement> subTds = subRow.findElements(By.xpath(".//td"));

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

    public boolean goToNextPage() {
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

    public List<List<String>> buildFinalRows(List<String> pricingHeaders,
                                             LinkedHashSet<String> masterChargeHeaderSet,
                                             List<CombinedRecord> records) {
        if (pricingHeaders == null) pricingHeaders = new ArrayList<>();
        List<String> chargeHeaders = new ArrayList<>(masterChargeHeaderSet);

        List<String> finalHeader = new ArrayList<>();
        finalHeader.addAll(pricingHeaders);
        finalHeader.addAll(chargeHeaders);

        List<List<String>> finalRows = new ArrayList<>();
        finalRows.add(finalHeader);

        for (CombinedRecord rec : records) {
            List<String> row = new ArrayList<>();
            row.addAll(rec.pricingRow);
            for (String ch : chargeHeaders) {
                row.add(rec.chargeMap.getOrDefault(ch, ""));
            }
            finalRows.add(row);
        }
        return finalRows;
    }

    public void writeSectionFile(String filePath,
                                 String sheetName,
                                 List<String> pricingHeaders,
                                 LinkedHashSet<String> chargeHeaders,
                                 List<CombinedRecord> records) throws IOException {
        List<List<String>> rows = buildFinalRows(pricingHeaders, chargeHeaders, records);
        ExcelUtils.writeRows(filePath, sheetName, rows);
        System.out.println("✅ Written: " + filePath);
    }
}