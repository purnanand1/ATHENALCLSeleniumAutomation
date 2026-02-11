import org.openqa.selenium.Alert;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.time.Duration;

public class E2etestNGproject {


    public static void main(String[] args) throws InterruptedException, AWTException {

        // Set path to your local ChromeDriver (ensure this path is correct on your machine)
        System.setProperty("webdriver.chrome.driver",
                "C:\\Users\\PTH174\\OneDrive - Maersk Group\\personal data\\Selenium\\chromedriver.exe");

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*"); // helpful in some enterprise setups
        options.addArguments("--disable-popup-blocking");

        options.addArguments("--disable-password-manager");
        options.addArguments("--disable-save-password-bubble");

        WebDriver driver = new ChromeDriver(options);


        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
        driver.manage().window().maximize();
        driver.get("https://rahulshettyacademy.com/client/#/dashboard/dash");

        driver.findElement(By.xpath("//input[@id='userEmail']")).sendKeys("purna@gmail.com");
        driver.findElement(By.xpath("//input[@id='userPassword']")).sendKeys("1234");

        driver.findElement(By.xpath("//input[@id='login']")).click();




        WebDriverWait wait = new WebDriverWait(driver, java.time.Duration.ofSeconds(4000));

        Robot robot = new Robot();
        robot.setAutoDelay(2000);          // small delay between events

        Thread.sleep(800);                // wait for popup to appear (tune as needed)
        robot.keyPress(KeyEvent.VK_ENTER);
        robot.keyRelease(KeyEvent.VK_ENTER);







    }

}
