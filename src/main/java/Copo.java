import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.Duration;

public class Copo {


    private WebDriver driver;

    @Test(priority = 1)

    public void setup() throws InterruptedException {
        System.setProperty("webdriver.chrome.driver",
                "C:\\Users\\PTH174\\OneDrive - Maersk Group\\personal data\\Selenium\\chromedriver.exe");
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*"); // helpful in some enterprise setups

        WebDriver driver = new ChromeDriver(options);


        driver.get("https://stage.naas.maersk.com/");

        driver.manage().window().maximize();


        Thread.sleep(2000);
        driver.findElement(By.id("i0116")).sendKeys("Stage.Pre-prod.Test.01@maersk.onmicrosoft.com");
        Thread.sleep(2000);
        driver.findElement(By.id("idSIButton9")).click();
        Thread.sleep(2000);
        driver.findElement(By.id("i0118")).sendKeys("nz(PMs3a5f)Zeu3t");
        Thread.sleep(2000);
        driver.findElement(By.id("idSIButton9")).click();
        Thread.sleep(2000);
        driver.findElement(By.id("KmsiCheckboxField")).click();
        Thread.sleep(2000);
        driver.findElement(By.xpath("//input[@class='win-button button_primary high-contrast-overrides button ext-button primary ext-primary']")).click();



    }

    }


