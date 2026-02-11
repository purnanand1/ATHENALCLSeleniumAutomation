import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;


import java.time.Duration;

public class Alert {


    public static void main(String[] args) throws InterruptedException {
        // Set path to your local ChromeDriver (ensure this path is correct on your machine)
        System.setProperty("webdriver.chrome.driver",
                "C:\\Users\\PTH174\\OneDrive - Maersk Group\\personal data\\Selenium\\chromedriver.exe");

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*"); // helpful in some enterprise setups

        WebDriver driver = new ChromeDriver(options);


        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
        driver.manage().window().maximize();
        driver.get("https://rahulshettyacademy.com/AutomationPractice/");

        driver.findElement(By.xpath("//input[@id='name']")).sendKeys("Rahul");

        driver.findElement(By.id("confirmbtn")).click();




     /*   driver.findElement(By.id("alertbtn")).click();

      String Altertmessage =driver.switchTo().alert().getText();

      System.out.println(Altertmessage);


        if (Altertmessage.contains("Rahul")) {
            System.out.println("Validation passed: Alert message contains Rahul");
        } else {
            System.out.println("Validation failed: Alert message does not contain Rahul");
        }


*/

        driver.switchTo().alert().dismiss();


    }
}
