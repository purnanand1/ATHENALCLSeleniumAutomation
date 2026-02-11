
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;


import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import org.openqa.selenium.support.ui.Wait;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

import java.time.Duration;
import java.util.List;


@Listeners(customlisteners.class)

public class firstclass {


    private WebDriver driver;

    @Test(priority = 1)

    public void setup() throws InterruptedException {
        System.setProperty("webdriver.chrome.driver",
                "C:\\Users\\PTH174\\OneDrive - Maersk Group\\personal data\\Selenium\\chromedriver.exe");
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*"); // helpful in some enterprise setups

        WebDriver driver = new ChromeDriver(options);


        driver.get("https://www.amazon.in/");

        driver.manage().window().maximize();

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(ExpectedConditions.titleContains("Amazon"));


        String actualTitle = driver.getTitle();
        System.out.println("Page title is: " + actualTitle);

        Assert.assertTrue(actualTitle.contains("Amazon"), "Title does not contain 'Amazon'");


        Thread.sleep(2000);
        driver.findElement(By.xpath("//select[@id='searchDropdownBox']")).click();
        WebElement dropdown = driver.findElement(By.xpath("//select[@id='searchDropdownBox']"));

        Select select = new Select(dropdown);

        select.selectByVisibleText("Electronics");

        String selectedValue = select.getFirstSelectedOption().getAttribute("value");
        Assert.assertEquals(selectedValue, "search-alias=electronics", "Value attribute mismatch!");


        WebElement search = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("twotabsearchtextbox")
                )
        );

        search.clear();
        search.sendKeys("boAt Rockerz 255 Pro");

        List<WebElement> Suggestionelement = wait.until(ExpectedConditions.visibilityOfAllElementsLocatedBy(By.xpath("//div[@class='s-suggestion-container']")));


        String target = "boAt Rockerz 255 Pro";
        boolean clicked = false;


        for (WebElement s : Suggestionelement) {

            String Text = s.getText().trim();

            if (Text.equalsIgnoreCase(target)) {
                s.click();

                clicked = true;
                break;
            }
        }


        WebElement Submitbutton = driver.findElement(By.id("nav-search-submit-button"));

        wait.until(ExpectedConditions.visibilityOf(Submitbutton)).click();


// 0) Wait for results to appear
        By productContainers = By.xpath("//h2[@aria-label='Rockerz 255 Pro+, 60HRS Battery, Fast Charge, IPX7, Dual Pairing, Low Latency, Magnetic Earbuds, in Ear Bluetooth Neckband, Wireless with Mic Earphones (Active Black)']");
        wait.until(ExpectedConditions.presenceOfAllElementsLocatedBy(productContainers));
         WebElement P = driver.findElement(productContainers);
// 1




        WebElement addButtonsInCard = P.findElement(
                By.xpath(".//button[@name='submit.addToCart']")
        );


        Thread.sleep(2000);

        addButtonsInCard.click();

    }
                }


