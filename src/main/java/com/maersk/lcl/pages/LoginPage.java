package com.maersk.lcl.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class LoginPage {

    private final WebDriver driver;

    public LoginPage(WebDriver driver) {
        this.driver = driver;
    }

    /** Uses the exact steps you had. */
    public void loginWithPreprodCreds() throws InterruptedException {
        Thread.sleep(2000);
        driver.findElement(By.id("i0116")).sendKeys("Pricing.PreProd.Test.01@maersk.onmicrosoft.com");
        Thread.sleep(2000);
        driver.findElement(By.id("idSIButton9")).click();
        Thread.sleep(2000);
        driver.findElement(By.id("i0118")).sendKeys("3rgL0ibA(brUd7=v"); // consider vault/secret mgmt in future
        Thread.sleep(2000);
        driver.findElement(By.id("idSIButton9")).click();
        Thread.sleep(2000);
        driver.findElement(By.id("KmsiCheckboxField")).click();
        Thread.sleep(2000);
        driver.findElement(By.xpath("//input[@class='win-button button_primary high-contrast-overrides button ext-button primary ext-primary']")).click();
    }
}