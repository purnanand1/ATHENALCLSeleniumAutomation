import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

public class ParkingCostTest  {

    WebDriver driver ;



    @Test(priority = 1)
    void Testsetup ()

    {
        System.setProperty("webdriver.chrome.driver",
                "C:\\Users\\PTH174\\OneDrive - Maersk Group\\personal data\\Selenium\\chromedriver.exe");
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*"); // helpful in some enterprise setups

        WebDriver driver = new ChromeDriver(options);
        driver.get("https://practice.expandtesting.com/webpark");


    }


    @Test(priority = 2)

    void calculateShortTermParcking ()

{
    ParkingPage page = new ParkingPage(driver);

    page.selectParckingLot("Short-Term Parking");

    page.enterEntryDetails("2026-01-30","10:59");

    page.enterExitDetails("2026-02-05","14:59");

    page.clickCalculate();


}

  @AfterMethod
    public void tearDown() {
        driver.quit();   // ✅ close browser
    }


}
