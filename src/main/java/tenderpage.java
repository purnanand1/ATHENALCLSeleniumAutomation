import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.testng.Assert;

public class tenderpage {



WebDriver driver;

    public void tenderpageaction() throws InterruptedException {

  //click on tender icon

          driver.findElement(By.xpath("//a[contains(@class,'sc-iyLcWo gprGUi')]//div[contains(@class,'sc-fCqsqp bEaFkj')]")).click();

             String COPOID = "CP-0025388";
          driver.findElement(By.id("textInput")).clear();
        driver.findElement(By.id("textInput")).sendKeys("COPOID");

        Thread.sleep(2000);

//Click on COPO ID
        driver.findElement(By.xpath("//p[@class='sc-a470691f-3 hhDOMh' and contains(., 'COPOID')]")).click();

        Thread.sleep(2000);

       String CollabID  = driver.findElement(By.xpath("//div[@class='sc-4bbb9248-0 jOLtuG'] //div[@class='sc-4bbb9248-0 jOLtuG']")).getText();


        String actualId = CollabID.replace("Collab ID:", "").trim();

        Assert.assertEquals(actualId, COPOID, "Collab ID mismatch!");



        driver.findElement(By.xpath("//div[contains(@class,'accordian-header') ] [contains(.,'Quotation')]"));


    }





}
