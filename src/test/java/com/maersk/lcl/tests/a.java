package com.maersk.lcl.tests;

import com.maersk.lcl.compare.BaseComparatorTest;
import com.maersk.lcl.compare.ComparisonAsserts;
import com.maersk.lcl.compare.ContractRateComparator;
import com.maersk.lcl.core.DriverFactory;
import com.maersk.lcl.flows.RateCaptureFlow;
import com.maersk.lcl.models.ChargeSection;
import com.maersk.lcl.models.TestConfig;
import com.maersk.lcl.pages.ContractRatesPage;
import com.maersk.lcl.pages.LoginPage;
import com.maersk.lcl.report.ReportStore;
import com.maersk.lcl.utils.Aliases;
import com.maersk.lcl.utils.LCLConstants;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Optional;
import org.testng.annotations.Parameters;
import org.testng.annotations.Test;

import java.io.File;
import java.math.BigDecimal;

public class a extends BaseComparatorTest {


    private WebDriver driver;
    private RateCaptureFlow flow;



    @Parameters({"customerCode", "date", "month", "year"})
    @BeforeClass
    public void setUp(
            @Optional("LCL-TEST1") String customerCode,
            @Optional("11") String date,
            @Optional("06") String month,
            @Optional("2028") String year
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



    @Test(priority = 3, dependsOnMethods = "capture_and_store",
            dataProvider = "ConfigByCaseNo", dataProviderClass = dataprovider.ExcelDataProvider.class)
    public void compareOceanRates_3(TestConfig excelCfg) throws Exception {

        runComparison(
                excelCfg,
                LCLConstants.GENERATED_OCEAN_FILE,
                LCLConstants.GENERATED_OCEAN_SHEET,
                LCLConstants.REFERENCE_FILE,
                LCLConstants.REF_SHEET_OCEAN,
                "ocean_contracted",
                3,
                "OCEAN CONTRACTED"
        );
    }


}
