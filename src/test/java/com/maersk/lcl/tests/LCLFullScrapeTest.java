package com.maersk.lcl.tests;
import com.maersk.lcl.models.TestConfig;
import com.maersk.lcl.report.ReportStore;
import com.maersk.lcl.core.DriverFactory;
import com.maersk.lcl.flows.RateCaptureFlow;
import com.maersk.lcl.models.ChargeSection;
import com.maersk.lcl.pages.ContractRatesPage;
import com.maersk.lcl.pages.LoginPage;
import com.maersk.lcl.utils.Aliases;
import com.maersk.lcl.utils.LCLConstants;

import com.maersk.lcl.compare.ContractRateComparator;
import com.maersk.lcl.compare.ComparisonAsserts;

import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.*;

import java.io.File;
import java.math.BigDecimal;

public class LCLFullScrapeTest {

    private WebDriver driver;
    private RateCaptureFlow flow;



    @Parameters({"customerCode", "date", "month", "year"})
    @BeforeClass
    public void setUp(
            @Optional("IN02350825T4") String customerCode,
            @Optional("15") String date,
            @Optional("02") String month,
            @Optional("2026") String year
    ) {

        new File(LCLConstants.OUTPUT_DIR).mkdirs();

        driver = DriverFactory.createChrome();
        flow = new RateCaptureFlow(driver);
    }

    // ========== STEP 1 — LOGIN ==========
    @Test(priority = 1)
    public void login_preprod() throws InterruptedException {
        driver.get(LCLConstants.APP_URL);
        LoginPage login = new LoginPage(driver);
        login.loginWithPreprodCreds();
    }

    // ========== STEP 2 — CAPTURE UI ==========
    @Parameters({"customerCode", "date", "month", "year"})
    @Test(priority = 2, dependsOnMethods = "login_preprod")
    public void capture_and_store(String customerCode, String date, String month, String year) throws Exception {

        ContractRatesPage page = new ContractRatesPage(driver);
        page.openContractRatesTab();
        page.filterCustomer(customerCode);
        page.selectValidityAndSearch(date, month, year);

        int currentPage = 1;
        while (true) {
            flow.capturePricingAndCharges();

            if (flow.pricingHeaders == null) {
                flow.pricingHeaders = flow.readPricingHeaders();
            }

            if (!flow.goToNextPage()) break;

            currentPage++;
            Thread.sleep(1500);
        }

        // Write the combined generated files
        flow.writeSectionFile(
                LCLConstants.GENERATED_OCEAN_FILE,
                LCLConstants.GENERATED_OCEAN_SHEET,
                flow.pricingHeaders,
                flow.masterHeaders.get(ChargeSection.OCEAN),
                flow.sectionRecords.get(ChargeSection.OCEAN)
        );

        flow.writeSectionFile(
                LCLConstants.GENERATED_ORIGIN_FILE,
                LCLConstants.GENERATED_ORIGIN_SHEET,
                flow.pricingHeaders,
                flow.masterHeaders.get(ChargeSection.ORIGIN),
                flow.sectionRecords.get(ChargeSection.ORIGIN)
        );

        flow.writeSectionFile(
                LCLConstants.GENERATED_DEST_FILE,
                LCLConstants.GENERATED_DEST_SHEET,
                flow.pricingHeaders,
                flow.masterHeaders.get(ChargeSection.DESTINATION),
                flow.sectionRecords.get(ChargeSection.DESTINATION)
        );

        Assert.assertNotNull(flow.pricingHeaders, "Pricing headers should not be null.");
    }

    // ========== STEP 3 — RUN CONTRACTED RATE COMPARISONS ==========

    @Test(priority = 3, dependsOnMethods = "capture_and_store",dataProvider = "ConfigByCaseNo",dataProviderClass = dataprovider.ExcelDataProvider.class)
    public void compareOceanRates_3(TestConfig excelCfg) throws Exception {

        System.out.println("\n=== Comparing Ocean Contracted Rates ===\n");


        System.out.println("Using Test Case: " + excelCfg.testCaseNo + " - " + excelCfg.testCaseName);
        System.out.println("KEY_COLS        : " + excelCfg.KEY_COLS);
        System.out.println("COMPARE_COLUMNS : " + excelCfg.COMPARE_COLUMNS);



        ContractRateComparator.CompareConfig cfg = new ContractRateComparator.CompareConfig();

        cfg.generatedPath = LCLConstants.GENERATED_OCEAN_FILE;
        cfg.generatedSheet = LCLConstants.GENERATED_OCEAN_SHEET;
        cfg.referencePath = LCLConstants.REFERENCE_FILE;
        cfg.referenceSheet = LCLConstants.REF_SHEET_OCEAN;



        // ✅ Use the UPPER_SNAKE_CASE fields from Excel-driven POJO
        cfg.withKeyColumns(excelCfg.KEY_COLS)
                .withCompareColumns(excelCfg.COMPARE_COLUMNS);




        cfg.numericTolerance = new BigDecimal("0.01");
        cfg.writeCsv = true;
        cfg.writeHtml = true;
        cfg.outputDir = LCLConstants.OUTPUT_DIR;
        cfg.outputPrefix = "ocean_contracted";

        ContractRateComparator.ComparisonResult result =
                ContractRateComparator.compare(cfg);


        int testNumber = Integer.parseInt(excelCfg.testCaseNo);

// store for reporting
        ReportStore.add(testNumber, "OCEAN CONTRACTED", cfg.outputPrefix, result);

        ComparisonAsserts.assertNoDifferences(result);
        ComparisonAsserts.assertNoMissingOnEitherSide(result);
    }

    @Test(priority = 4, dependsOnMethods = "capture_and_store",dataProvider = "ConfigByCaseNo",dataProviderClass = dataprovider.ExcelDataProvider.class)
    public void compareOriginRates_4(TestConfig excelCfg)throws Exception {

        System.out.println("\n=== Comparing Origin Contracted Rates ===\n");

        ContractRateComparator.CompareConfig cfg = new ContractRateComparator.CompareConfig();

        cfg.generatedPath = LCLConstants.GENERATED_ORIGIN_FILE;
        cfg.generatedSheet = LCLConstants.GENERATED_ORIGIN_SHEET;
        cfg.referencePath = LCLConstants.REFERENCE_FILE;
        cfg.referenceSheet = LCLConstants.REF_SHEET_ORIGIN;

        cfg.withKeyColumns(excelCfg.KEY_COLS)
                .withCompareColumns(excelCfg.COMPARE_COLUMNS)
                .withNumericColumns(excelCfg.COMPARE_COLUMNS);


        cfg.numericTolerance = new BigDecimal("0.01");
        cfg.writeCsv = true;
        cfg.writeHtml = true;
        cfg.outputDir = LCLConstants.OUTPUT_DIR;
        cfg.outputPrefix = "origin_contracted";

        ContractRateComparator.ComparisonResult result =
                ContractRateComparator.compare(cfg);

        ReportStore.add(4, "ORIGIN CONTRACTED", cfg.outputPrefix, result);
        ComparisonAsserts.assertNoDifferences(result);
        ComparisonAsserts.assertNoMissingOnEitherSide(result);
    }

    @Test(priority = 5, dependsOnMethods = "capture_and_store",dataProvider = "ConfigByCaseNo",dataProviderClass = dataprovider.ExcelDataProvider.class)
    public void compareDestinationRates_5(TestConfig excelCfg) throws Exception {

        System.out.println("\n=== Comparing Destination Contracted Rates ===\n");

        ContractRateComparator.CompareConfig cfg = new ContractRateComparator.CompareConfig();

        cfg.generatedPath = LCLConstants.GENERATED_DEST_FILE;
        cfg.generatedSheet = LCLConstants.GENERATED_DEST_SHEET;
        cfg.referencePath = LCLConstants.REFERENCE_FILE;
        cfg.referenceSheet = LCLConstants.REF_SHEET_DESTINATION;


        cfg.withKeyColumns(excelCfg.KEY_COLS)
                .withCompareColumns(excelCfg.COMPARE_COLUMNS)
                .withNumericColumns(excelCfg.COMPARE_COLUMNS);


        cfg.numericTolerance = new BigDecimal("0.01");
        cfg.writeCsv = true;
        cfg.writeHtml = true;
        cfg.outputDir = LCLConstants.OUTPUT_DIR;
        cfg.outputPrefix = "destination_contracted";

        ContractRateComparator.ComparisonResult result =
                ContractRateComparator.compare(cfg);
        ReportStore.add(5, "DESTINATION CONTRACTED", cfg.outputPrefix, result);
        ComparisonAsserts.assertNoDifferences(result);
        ComparisonAsserts.assertNoMissingOnEitherSide(result);
    }


    @Test(priority = 6, dependsOnMethods = "capture_and_store",dataProvider = "ConfigByCaseNo",dataProviderClass = dataprovider.ExcelDataProvider.class)
    public void compareOriginRatesPriceUom_6(TestConfig excelCfg) throws Exception {

        System.out.println("\n=== Comparing Origin Contracted Rates ===\n");

        ContractRateComparator.CompareConfig cfg = new ContractRateComparator.CompareConfig();

        cfg.generatedPath = LCLConstants.GENERATED_ORIGIN_FILE;
        cfg.generatedSheet = LCLConstants.GENERATED_ORIGIN_SHEET;
        cfg.referencePath = LCLConstants.REFERENCE_FILE;
        cfg.referenceSheet = LCLConstants.REF_SHEET_ORIGIN;

        // ===============================
        // ⭐ FULLY FLEXIBLE CONFIGURATION
        // ===============================

        // 👉 Change these anytime you want
        cfg.withKeyColumns(excelCfg.KEY_COLS)
                .withCompareColumns(excelCfg.COMPARE_COLUMNS);

        // Mark numeric fields
        cfg.withNumericColumns(excelCfg.COMPARE_COLUMNS);

        // Set tolerance for numeric fields
        cfg.numericTolerance = new BigDecimal("0.01");

        // Output settings
        cfg.writeCsv = true;
        cfg.writeHtml = true;
        cfg.outputDir = LCLConstants.OUTPUT_DIR;
        cfg.outputPrefix = "origin_contracted";

        // ===============================
        // RUN COMPARISON
        // ===============================
        ContractRateComparator.ComparisonResult result =
                ContractRateComparator.compare(cfg);

        ReportStore.add(6, "ORIGIN PRICE + UOM", cfg.outputPrefix, result);

        // ===============================
        // ASSERT
        // ===============================
        ComparisonAsserts.assertNoDifferences(result);
        ComparisonAsserts.assertNoMissingOnEitherSide(result);

    }

    @Test(priority = 7, dependsOnMethods = "capture_and_store",dataProvider = "ConfigByCaseNo",dataProviderClass = dataprovider.ExcelDataProvider.class)
    public void compareOriginRatesForAll_7(TestConfig excelCfg) throws Exception {

        System.out.println("\n=== Comparing Origin Contracted Rates ===\n");

        // Create config
        ContractRateComparator.CompareConfig cfg = new ContractRateComparator.CompareConfig();

        // File paths + sheets
        cfg.generatedPath = LCLConstants.GENERATED_ORIGIN_FILE;
        cfg.generatedSheet = LCLConstants.GENERATED_ORIGIN_SHEET;
        cfg.referencePath = LCLConstants.REFERENCE_FILE;
        cfg.referenceSheet = LCLConstants.REF_SHEET_ORIGIN;

        // ===========================================
        //   🔥 ENABLE ALIASES (important!)
        // ===========================================
        cfg.aliases = Aliases.defaultAliasMap();
        System.out.println("ALIASES LOADED = " + cfg.aliases.keySet());

        // ===========================================
        //   🔑 KEY COLUMNS
        // ===========================================
        cfg.withKeyColumns(excelCfg.KEY_COLS)
                .withCompareColumns(excelCfg.COMPARE_COLUMNS);

        System.out.println("COMPARE COLUMNS REQUESTED = " + cfg.compareColumns);

        // ===========================================
        //   🔢 NUMERIC FIELDS
        // ===========================================
        cfg.withNumericColumns(excelCfg.COMPARE_COLUMNS);


        cfg.numericTolerance = new BigDecimal("0.01");

        // ===========================================
        //   📤 OUTPUT SETTINGS
        // ===========================================
        cfg.writeCsv = true;
        cfg.writeHtml = true;
        cfg.outputDir = LCLConstants.OUTPUT_DIR;
        cfg.outputPrefix = "origin_contracted";

        // ===========================================
        //   🚀 RUN COMPARATOR
        // ===========================================
        ContractRateComparator.ComparisonResult result =
                ContractRateComparator.compare(cfg);

        // Store report
        ReportStore.add(7, "compareOriginRatesForAll", cfg.outputPrefix, result);

        // ===========================================
        //   ✔ ASSERTIONS
        // ===========================================
        ComparisonAsserts.assertNoDifferences(result);
        ComparisonAsserts.assertNoMissingOnEitherSide(result);
    }


    @AfterSuite(alwaysRun = true)
    public void tearDownSuite() {
        try {
            if (driver != null) {
                driver.quit();
            }
        } catch (Exception e) {
            System.err.println("Error while quitting driver: " + e.getMessage());
        }


   /* @AfterSuite(alwaysRun = true)
    public void tearDownSuite() {
        try {
            System.out.println("Writing Excel & HTML Summary. Entries: " + ReportStore.entries.size());
            new File(LCLConstants.OUTPUT_DIR).mkdirs();

            ExcelSummaryWriter.writeWorkbook(ReportStore.entries, LCLConstants.OUTPUT_DIR);
            HTMLSummaryWriter.writeHtmlSummary(ReportStore.entries, LCLConstants.OUTPUT_DIR);

            System.out.println("Summary reports generated in: " + LCLConstants.OUTPUT_DIR);

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            ReportStore.clear();
        } */
    }

}

