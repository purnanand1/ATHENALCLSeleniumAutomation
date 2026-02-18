package com.maersk.lcl.pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.time.Month;
import java.util.List;

public class ContractRatesPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    public ContractRatesPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    public void ContractedRatesUploadTab() throws InterruptedException {
        Thread.sleep(5000);


        driver.findElement(By.xpath("(//div[contains(@class,'KAsvU')])[1]")).click();

        Thread.sleep(5000);

    }

    public void openContractRatesTab() throws InterruptedException {
        Thread.sleep(5000);
        driver.findElement(By.xpath("(//div[contains(@class,'KAsvU')])[3]")).click();
        Thread.sleep(5000);
    }

    public void filterCustomer(String valueToSelect) throws InterruptedException {
        WebElement dropdownContainer = driver.findElement(By.xpath("(//div[@class='MultiSelect__input-container css-19bb58m'])[5]"));
        wait.until(ExpectedConditions.elementToBeClickable(dropdownContainer)).click();
        WebElement inputElement = dropdownContainer.findElement(By.tagName("input"));
        inputElement.sendKeys(valueToSelect);

        Thread.sleep(5000);
        WebElement dropdownMenu = driver.findElement(By.id("react-select-6-listbox"));
        List<WebElement> optionslist = dropdownMenu.findElements(By.className("MultiSelect__option"));
        for (WebElement option : optionslist) {
            if (option.getText().trim().equalsIgnoreCase(valueToSelect)) {


                option.click();
                break;
            }
        }
        Thread.sleep(2000);
    }

    public void selectValidityAndSearch(String date, String month, String year) throws InterruptedException {
        WebElement calendarBtn = driver.findElement(By.xpath("//mc-input[@id='validity']")).getShadowRoot()
                .findElement(By.cssSelector(".affix.type-suffix")).getShadowRoot()
                .findElement(By.cssSelector("#mi-calendar"));
        calendarBtn.click();
        Thread.sleep(5000);

        WebElement yearDropdown = driver.findElement(By.xpath("//button[@value='2026']"));
        yearDropdown.click();

        while (true) {
            List<WebElement> yearElements = driver.findElements(By.xpath(
                    "//div[contains(@class, 'react-datepicker__year-text') and (contains(@class, '--selected') or contains(@class, '--today') or @tabindex='-1') and text()='" + year + "']"));
            if (!yearElements.isEmpty()) {
                yearElements.get(0).click();
                break;
            } else {
                WebElement firstYearElement = driver.findElement(By.xpath("(//div[@class='react-datepicker__year-text'])[1]"));
                int firstYear = Integer.parseInt(firstYearElement.getText());
                if (Integer.parseInt(year) < firstYear) {
                    driver.findElement(By.xpath("//i[contains(@class,'mi-double-chevron-left')]")).click();
                } else {
                    driver.findElement(By.xpath("//i[contains(@class,'mi-double-chevron-right')]")).click();
                }
                Thread.sleep(2000);
            }
        }

        Thread.sleep(2000);

        String[] monthNames = {
                "January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"
        };

        String monthName = monthNames[Integer.parseInt(month) - 1];

        // Example: monthName = "March"

        WebElement monthElement = driver.findElement(By.xpath("//div[@aria-label='Choose " + monthName + " " + year + "']"));
       String Month1 = monthElement.getText();

       System.out.println(Month1);
        monthElement.click();

        driver.findElement(By.xpath("//div[contains(@aria-label, '" + date + "') and contains(@class, 'react-datepicker__day')]")).click();
        Thread.sleep(2000);

        driver.findElement(By.id("Search")).click();
        Thread.sleep(2000);
    }
}