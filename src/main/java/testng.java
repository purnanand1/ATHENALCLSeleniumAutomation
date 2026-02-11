


import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import org.testng.SkipException;

import org.testng.annotations.BeforeClass;


import java.time.Duration;

public class testng {

    private WebDriver driver;

    @BeforeClass(alwaysRun = true)
    public void setUp() {
        // Helps with some Selenium 4 transport issues
        System.setProperty("webdriver.http.factory", "jdk-http-client");

        try {
            WebDriverManager.chromedriver().setup();

            ChromeOptions options = new ChromeOptions();
            // Try first WITHOUT this; add it back only if needed:
            // options.addArguments("--remote-allow-origins=*");
            options.addArguments("--start-maximized");
            // If UI is blocked or VM has no display, uncomment:
            // options.addArguments("--headless=new", "--disable-gpu", "--window-size=1920,1080");

            driver = new ChromeDriver(options);
            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
            System.out.println("✅ Driver started: " + driver);
        } catch (Exception e) {
            System.err.println("❌ Configuration failure in @BeforeClass: " + e.getMessage());
            e.printStackTrace(); // <- this is what we need to see
            throw new SkipException("Skipping tests due to driver init failure: " + e);
        }
    }

}