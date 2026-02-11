
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.NoSuchElementException;

public class standalone {

    public static void main(String[] args) throws InterruptedException {
        // Set path to your local ChromeDriver (ensure this path is correct on your machine)
        System.setProperty("webdriver.chrome.driver",
                "C:\\Users\\PTH174\\OneDrive - Maersk Group\\personal data\\Selenium\\chromedriver.exe");

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*"); // helpful in some enterprise setups

        WebDriver driver = new ChromeDriver(options);
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));

        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
        driver.manage().window().maximize();
        driver.get("https://www.spicejet.com/");
driver.findElement(By.xpath("(//div[@class='css-1dbjc4n r-1awozwy r-18u37iz r-1wtj0ep'])[1]")).click();
        Thread.sleep(2000);
driver.findElement(By.xpath("//div[text()='Ayodhya']")).click();
        Thread.sleep(2000);
driver.findElement(By.xpath("//div[text()='Chennai']")).click();
        Thread.sleep(4000);


//List<WebElement> Calenderlocator =driver.findElements(By.xpath("//div[@class='css-76zvg2 r-homxoj r-adyw6z r-1kfrs79']"));
     // System.out.println(  Calenderlocator.size());



// INPUTS
        String date  = "19";
        String month = "January";
        String year  = "2026";
        String expectedMonthYear = month + " " + year;

// LOCATORS FROM YOUR DOM
        By monthHeaders = By.xpath("//div[@class='css-76zvg2 r-homxoj r-adyw6z r-1kfrs79']");



//

        List<WebElement> headers = driver.findElements(monthHeaders);
        System.out.println("Month headers found: " + headers.size());

        boolean dateClicked = false;

        for (WebElement header : headers) {

            String headerText = header.getText().trim();
            System.out.println("Checking month: " + headerText);

            if (headerText.equalsIgnoreCase(expectedMonthYear)) {

                // ✅ Step 1: Move to the correct MONTH CONTAINER
                WebElement monthContainer = header.findElement(
                        By.xpath("ancestor::div[starts-with(@data-testid,'undefined-month')]")
                );

                // ✅ Step 2: Find the DATE only inside that month
                By dayLocator = By.xpath(
                        ".//div[@class='css-76zvg2 r-homxoj r-ubezar r-16dba41' " +
                                "and normalize-space()='" + date + "']"
                );

                // ✅ Wait until date appears inside the month container
                wait.until(driver1->
                        monthContainer.findElements(dayLocator).size() > 0
                );

                WebElement dayElement = monthContainer.findElement(dayLocator);

                // ✅ Scroll and click safely
                ((JavascriptExecutor) driver)
                        .executeScript("arguments[0].scrollIntoView({block:'center'});", dayElement);

                ((JavascriptExecutor) driver)
                        .executeScript("arguments[0].click();", dayElement);

                System.out.println("✅ Clicked date " + date + " in " + headerText);
                dateClicked = true;
                break;
            }
        }

        if (!dateClicked) {
            throw new NoSuchElementException(
                    "Date " + date + " not found in month " + expectedMonthYear
            );
        }

    }
}

