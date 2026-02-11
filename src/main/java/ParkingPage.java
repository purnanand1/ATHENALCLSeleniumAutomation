
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import org.openqa.selenium.support.ui.Select;

public class ParkingPage {

    WebDriver driver;

    public ParkingPage(WebDriver driver) {
        this.driver = driver;

    }

    By parkingLot = By.id("parkingLot");

    By entryDate = By.id("entryDate");

    By entryTime = By.id("entryTime");

    By exitDate = By.id("exitDate");

    By exitTime = By.id("exitTime");
    By calculateCost = By.id("calculateCost");

    public void selectParckingLot(String LotType) {


        Select select = new Select(driver.findElement(parkingLot));
        select.selectByVisibleText(LotType);

    }

    public void enterEntryDetails(String Date, String Time) {
        driver.findElement(entryDate).clear();
        driver.findElement(entryDate).sendKeys(Date);
        driver.findElement(entryTime).clear();
        driver.findElement(entryTime).sendKeys(Time);
    }

  public  void enterExitDetails(String Date, String Time) {
        driver.findElement(exitDate).clear();
        driver.findElement(exitDate).sendKeys(Date);
        driver.findElement(exitTime).clear();
        driver.findElement(exitTime).sendKeys(Time);
    }

    public void clickCalculate() {
        driver.findElement(calculateCost).click();

    }


}



