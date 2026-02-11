import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.time.Duration;

public class test1 {


    public static void main(String[] args) throws InterruptedException, IOException, AWTException {
        (new File("C:\\Users\\PTH174\\Downloads\\LCL_Out\\")).mkdirs();
        System.setProperty("webdriver.chrome.driver", "C:\\Users\\PTH174\\OneDrive - Maersk Group\\personal data\\Selenium\\chromedriver.exe");
        ChromeOptions options = new ChromeOptions();
        options.addArguments(new String[]{"--remote-allow-origins=*"});
        WebDriver driver = new ChromeDriver(options);
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10L));
        driver.manage().window().maximize();
        driver.get("https://pricing-preprod.maersk.com/lcl");
        Thread.sleep(2000L);
        driver.findElement(By.id("i0116")).sendKeys(new CharSequence[]{"Pricing.PreProd.Test.01@maersk.onmicrosoft.com"});
        Thread.sleep(2000L);
        driver.findElement(By.id("idSIButton9")).click();
        Thread.sleep(2000L);
        driver.findElement(By.id("i0118")).sendKeys(new CharSequence[]{"%W2&mofmOm1i0bgW"});
        Thread.sleep(2000L);
        driver.findElement(By.id("idSIButton9")).click();
        Thread.sleep(2000L);
        driver.findElement(By.id("KmsiCheckboxField")).click();
        Thread.sleep(2000L);
        driver.findElement(By.xpath("//input[@class='win-button button_primary high-contrast-overrides button ext-button primary ext-primary']")).click();
        Thread.sleep(5000L);

        // Navigate to Contracted Rates Upload tab
        WebElement contracttabicon = driver.findElement(By.xpath("//span[contains(text(),'Contracted Rates Upload')]"));
        contracttabicon.click();

// Wait for upload area to appear
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        WebElement uploadArea = wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//div[contains(text(),'Select files') or contains(text(),'drag here')]")
        ));
        uploadArea.click();

// File path
        String filePath = "\"C:\\Users\\PTH174\\Downloads\\STAFSJO VALVES AB 2026 H1 SRT.xlsx\"";

// Copy path to clipboard
        StringSelection selection = new StringSelection(filePath);
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, null);

// Use Robot to paste + Enter
        Robot robot = new Robot();
        robot.delay(1000);

        robot.keyPress(KeyEvent.VK_CONTROL);
        robot.keyPress(KeyEvent.VK_V);
        robot.keyRelease(KeyEvent.VK_V);
        robot.keyRelease(KeyEvent.VK_CONTROL);

        robot.delay(800);
        robot.keyPress(KeyEvent.VK_ENTER);
        robot.keyRelease(KeyEvent.VK_ENTER);

// Optional wait for upload to finish
        robot.delay(3000);

// Click Upload button
        WebElement uploadButton = wait.until(
                ExpectedConditions.elementToBeClickable(By.id("primary"))
        );
        uploadButton.click();


    }

}
