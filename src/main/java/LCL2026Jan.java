import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.*;

import java.util.List;


public class LCL2026Jan {

    public static void main(String[] args) throws InterruptedException, IOException {

        System.setProperty("webdriver.chrome.driver",
                "C:\\Users\\PTH174\\OneDrive - Maersk Group\\personal data\\Selenium\\chromedriver.exe");
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*"); // helpful in some enterprise setups

        WebDriver driver = new ChromeDriver(options);

        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
        driver.manage().window().maximize();
        driver.get("https://pricing-preprod.maersk.com/lcl");

        // Login
        Thread.sleep(2000);
        driver.findElement(By.id("i0116")).sendKeys("pricing.preprod.Test.01@maersk.onmicrosoft.com");
        Thread.sleep(2000);
        driver.findElement(By.id("idSIButton9")).click();
        Thread.sleep(2000);
        driver.findElement(By.id("i0118")).sendKeys("97e/e0KzGmstp/Ep");
        Thread.sleep(2000);
        driver.findElement(By.id("idSIButton9")).click();
        Thread.sleep(2000);
        driver.findElement(By.id("KmsiCheckboxField")).click();
        Thread.sleep(2000);
        driver.findElement(By.xpath("//input[@class='win-button button_primary high-contrast-overrides button ext-button primary ext-primary']")).click();


      /*  // Navigate to Contracted Rates Upload tab
        WebElement contracttabicon = driver.findElement(By.xpath("//span[contains(text(),'Contracted Rates Upload')]"));
        contracttabicon.click();

// Wait and click upload area
        Thread.sleep(2000);
        WebElement uploadfile = driver.findElement(By.xpath("//div[text()='Select files or drag here to upload']"));
        uploadfile.click();

// Set file path to clipboard (no extra quotes!)
        String filePath = "C:\\Users\\PTH174\\OneDrive - Maersk Group\\testing\\LCL Athena UAT\\LCL ZONE\\LCL Contract SRT 2.0_Zone Base_NewUpload -for Amendment -NON Stakable.xlsx";
        StringSelection filePathSelection = new StringSelection(filePath);
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(filePathSelection, null);

// Use Robot to paste and press Enter
        Robot robot = new Robot();
        robot.delay(1000);
        robot.keyPress(KeyEvent.VK_CONTROL);
        robot.keyPress(KeyEvent.VK_V);
        robot.keyRelease(KeyEvent.VK_V);
        robot.keyRelease(KeyEvent.VK_CONTROL);
        robot.delay(1000);
        robot.keyPress(KeyEvent.VK_ENTER);
        robot.keyRelease(KeyEvent.VK_ENTER);

// Wait for upload to complete (adjust delay if needed)
        robot.delay(3000);

// Click the Upload button
        WebElement uploadButton = driver.findElement(By.cssSelector("mc-button.upload-btn#primary")); // or use XPath if needed
        uploadButton.click();*/


        // Navigate to contract rate tab
        Thread.sleep(5000);
        driver.findElement(By.xpath("(//div[contains(@class,'KAsvU')])[3]")).click();
        Thread.sleep(5000);



        // Locate the dropdown container
        WebElement dropdownContainer = driver.findElement(By.xpath("(//div[@class='MultiSelect__input-container css-19bb58m'])[5]"));

// Wait until the dropdown container is visible and clickable
        WebDriverWait wait = new WebDriverWait(driver, 10);
        wait.until(ExpectedConditions.elementToBeClickable(dropdownContainer));

        // Click on the container to activate the dropdown
        dropdownContainer.click();

// Locate the input element inside the container
        WebElement inputElement = dropdownContainer.findElement(By.tagName("input"));

// Send keys to the input element
        String valueToSelect = "LCL-TEST1";
        inputElement.sendKeys(valueToSelect);

        Thread.sleep(5000);


// Locate the dropdown menu using its id
        WebElement dropdownMenu = driver.findElement(By.id("react-select-6-listbox"));

// Get all the options within the dropdown menu
        List<WebElement> optionslist = dropdownMenu.findElements(By.className("MultiSelect__option"));

        // Iterate through the options and select the one with the desired text
        for (WebElement option : optionslist) {
            if (option.getText().trim().equals(valueToSelect)) {
                option.click();
                break;
            }
        }



        Thread.sleep(2000);



        // Date selection
        String date = "11";
        String month = "06";
        String year = "2028";

        WebElement a= driver.findElement(By.xpath("//mc-input[@id='validity']")).getShadowRoot()
                .findElement(By.cssSelector(".affix.type-suffix")).getShadowRoot()
                .findElement(By.cssSelector("#mi-calendar"));

        a.click();
        Thread.sleep(5000);

        WebElement yearDropdown = driver.findElement(By.xpath("//button[@value='2026']"));
        yearDropdown.click();



        // Loop to find the correct year
        while (true) {
            List<WebElement> yearElements = driver.findElements(By.xpath("\n" +
                    "//div[contains(@class, 'react-datepicker__year-text') and (contains(@class, '--selected') or contains(@class, '--today') or @tabindex='-1') and text()='" + year + "']"));
            if (!yearElements.isEmpty()) {
                yearElements.get(0).click();
                break;
            } else {
                WebElement firstYearElement = driver.findElement(By.xpath("(//div[@class='react-datepicker__year-text'])[1]"));
                int firstYear = Integer.parseInt(firstYearElement.getText());
                if (Integer.parseInt(year) < firstYear) {
                    driver.findElement(By.xpath("//i[@class='sc-dUOoGL sc-WsMwQ wAMFy cNXzJN icon mi-20px mi-double-chevron-left']")).click();
                } else {
                    driver.findElement(By.xpath("//i[@class='sc-dUOoGL sc-WsMwQ wAMFy cNXzJN icon mi-20px mi-double-chevron-right']")).click();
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

        WebElement monthElement = driver.findElement(By.xpath("//div[@aria-label='Choose " + monthName + " " + year + "']"));
        monthElement.click();



        driver.findElement(By.xpath("//div[contains(@aria-label, '" + date + "') and contains(@class, 'react-datepicker__day')]")).click();
        Thread.sleep(2000);

        driver.findElement(By.id("Search")).click();
        Thread.sleep(2000);

        // Accumulate data from all pages
        List<List<String>> allTableData = new ArrayList<>();
        List<List<String>> allSubheaderTableData = new ArrayList<>();
        List<List<String>> oceansTableData = new ArrayList<>();
        List<List<String>> originTableData = new ArrayList<>();
        List<List<String>> destinationTableData = new ArrayList<>();

        // Pagination logic
        int currentPage = 1;
        while (true) {
            captureTableDataAndExpand(driver, allTableData, allSubheaderTableData, oceansTableData, originTableData, destinationTableData);

            currentPage++;
            String paginationSelector = "pagination-button-2" ;
            List<WebElement> paginationElements = driver.findElements(By.id(paginationSelector));

            if (paginationElements.isEmpty()) {
                break;
            }

            WebElement element = paginationElements.get(0);
            ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", element);
            Thread.sleep(2000);
            element.click();
            Thread.sleep(2000);
        }

        // Write accumulated data to Excel files
        String generatedFilePath = "table_data.xlsx";
        String subheaderFilePath = "subheader_table_data.xlsx";
        String oceansFilePath = "oceans_table_data.xlsx";
        String originFilePath = "origin_table_data.xlsx";
        String destinationFilePath = "destination_table_data.xlsx";
        String referenceFilePath = "\"C:\\Users\\PTH174\\Downloads\\STAFSJO VALVES AB 2026 H1 SRT.xlsx\"";

        ExcelUtils.storeTableDataInExcel(allTableData, generatedFilePath);
        ExcelUtils.storeSubheaderTableDataInExcel(allSubheaderTableData, subheaderFilePath);
        ExcelUtils.storeTableDataInExcel(oceansTableData, oceansFilePath);
        ExcelUtils.storeTableDataInExcel(originTableData, originFilePath);
        ExcelUtils.storeTableDataInExcel(destinationTableData, destinationFilePath);


// Append subheader data to table data
        AppendExcel.appendSubheaderToTable(generatedFilePath, subheaderFilePath);
        System.out.println("Subheader data appended to table data successfully.");


        // Compare the results
        compareResults(generatedFilePath, "C:\\Users\\PTH174\\Downloads\\Upload File LCL test Auto 1.xlsx");

        // Process and print results
        processAndPrintResults(allTableData, allSubheaderTableData, oceansTableData, originTableData, destinationTableData);

        driver.quit();
    }

    public static class ExcelUtils {

        public static String storeTableDataInExcel(List<List<String>> tableData, String filePath) throws IOException {
            try (Workbook workbook = new XSSFWorkbook();
                 FileOutputStream fileOut = new FileOutputStream(filePath)) {
                Sheet sheet = workbook.createSheet("Table_Data");

                int rowNum = 0;
                for (List<String> rowData : tableData) {
                    Row row = sheet.createRow(rowNum++);
                    int cellNum = 0;
                    for (String cellData : rowData) {
                        Cell cell = row.createCell(cellNum++);
                        cell.setCellValue(cellData);
                    }
                }

                workbook.write(fileOut);
                System.out.println("The table data has been stored in '" + filePath + "'.");
            }
            return filePath;
        }

        public static String storeSubheaderTableDataInExcel(List<List<String>> tableData, String filePath) throws IOException {
            try (Workbook workbook = new XSSFWorkbook();
                 FileOutputStream fileOut = new FileOutputStream(filePath)) {
                Sheet sheet = workbook.createSheet("subheader_table_data");

                int rowNum = 0;
                for (List<String> rowData : tableData) {
                    Row row = sheet.createRow(rowNum++);
                    int cellNum = 0;
                    for (String cellData : rowData) {
                        Cell cell = row.createCell(cellNum++);
                        cell.setCellValue(cellData);
                    }
                }

                workbook.write(fileOut);
                System.out.println("The subheader table data has been stored in '" + filePath + "'.");
            }
            return filePath;
        }
    }

    public static void captureTableDataAndExpand(WebDriver driver, List<List<String>> allTableData, List<List<String>> allSubheaderTableData, List<List<String>> oceansTableData, List<List<String>> originTableData, List<List<String>> destinationTableData) throws InterruptedException, IOException {
        WebElement table = driver.findElement(By.xpath("//table[@class='sc-dlwSGQ kMQQgt table-wrapper']"));

        List<WebElement> tableHeaders = table.findElements(By.xpath(".//thead/tr/th"));
        List<String> headerData = new ArrayList<>();
        for (WebElement tableHeader : tableHeaders) {
            headerData.add(tableHeader.getText());
            System.out.print(tableHeader.getText() + " | ");
        }
        if (allTableData.isEmpty()) {
            allTableData.add(headerData);
        }

        List<WebElement> rows = table.findElements(By.xpath(".//tbody/tr"));
        for (WebElement row : rows) {
            List<WebElement> cells = row.findElements(By.xpath(".//td"));

            List<String> rowData = new ArrayList<>();
            for (WebElement cell : cells) {
                rowData.add(cell.getText());
                System.out.print(cell.getText() + " | ");
            }
            allTableData.add(rowData);
            System.out.println();
        }


        List<WebElement> expandButtons = driver.findElements(By.xpath("//td[@class='sc-aHwlN zcYCo table-cell expand']"));
        System.out.println("Expand buttons found: " + expandButtons.size());

        for (WebElement expandButton : expandButtons) {
            System.out.println("Clicking on expand button: " + expandButton.getText());
            ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", expandButton);
            expandButton.click();
            Thread.sleep(1000);

            WebElement contractIdElement = driver.findElement(By.xpath("//h5[@class='typography mds-headline--x-small']"));
            String contractId = contractIdElement.getText();
            System.out.println("Contract ID: " + contractId);

           /* WebElement contractStartDateElement = driver.findElement(By.xpath("//div[@class='sc-jtskMo egNxae tags']"));
            String contractStartDate = contractStartDateElement.getText();
            System.out.println("Contract Start Date: " + contractStartDate);

            WebElement contractEndDateElement = driver.findElement(By.xpath("//div[@class='sc-jtskMo eBnGTy tags']"));
            String contractEndDate = contractEndDateElement.getText();
            System.out.println("Contract End Date: " + contractEndDate);*/

            expandSubheaderRows(driver, allSubheaderTableData, oceansTableData, originTableData, destinationTableData);
            expandButton.click();
        }
    }

    public static void expandSubheaderRows(WebDriver driver, List<List<String>> allSubheaderTableData, List<List<String>> oceansTableData, List<List<String>> originTableData, List<List<String>> destinationTableData) throws InterruptedException, IOException {
        String[] headers = {"Oceans", "Origin", "Destination"};
        String[] headerLocators = {
                "//div[@class='sc-bWvspz gqavgB sc-e4918522-16 iHDbZn ocean-header']",
                "//div[@class='sc-bWvspz gqavgB sc-e4918522-16 iHDbZn origin-header']",
                "//div[@class='sc-bWvspz gqavgB sc-e4918522-16 iHDbZn destination-header']"
        };




        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        for (int i = 0; i < headers.length; i++) {
            try {


                WebElement headerElement = driver.findElement(By.xpath(headerLocators[i]));
                ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView(true);", headerElement);
                wait.until(ExpectedConditions.elementToBeClickable(headerElement)).click();
                Thread.sleep(1000);



                // Locate the table that follows the header
                String tableXPath = headerLocators[i] + "/following-sibling::div//table[contains(@class, 'table-wrapper')]";
                WebElement table = wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath(tableXPath)));

                System.out.println("Table for " + headers[i] + " is visible.");





                //WebElement table = driver.findElement(By.xpath(headerLocators[i] + "/following-sibling::div//table[@class='sc-gBcwRQ euVdkr table-wrapper']"));

                List<WebElement> subtableHeaders = table.findElements(By.xpath(".//thead/tr/th"));
                List<String> headerData = new ArrayList<>();
                for (WebElement subtableHeader : subtableHeaders) {
                    headerData.add(subtableHeader.getText());
                    System.out.print(subtableHeader.getText() + " | ");
                }
                if (allSubheaderTableData.isEmpty()) {
                    allSubheaderTableData.add(headerData);
                }
                System.out.println();

                List<WebElement> subRows = table.findElements(By.xpath(".//tbody/tr"));
                System.out.println(headers[i] + " subheader rows found: " + subRows.size());
                for (WebElement subRow : subRows) {
                    List<WebElement> cells = subRow.findElements(By.xpath(".//td"));
                    List<String> rowData = new ArrayList<>();
                    for (WebElement cell : cells) {
                        rowData.add(cell.getText());
                        System.out.print(cell.getText() + " | ");
                    }
                    allSubheaderTableData.add(rowData);
                    if (headers[i].equals("Oceans")) {
                        oceansTableData.add(rowData);
                    } else if (headers[i].equals("Origin")) {
                        originTableData.add(rowData);
                    } else if (headers[i].equals("Destination")) {
                        destinationTableData.add(rowData);
                    }
                    System.out.println();
                }
            } catch (Exception e) {
                System.out.println("Error expanding header: " + headers[i] + " - " + e.getMessage());
            }
        }
    }

    public static void compareResults(String generatedFilePath, String referenceFilePath) throws IOException {
        Combinedclass combinedClass = new Combinedclass();

        Map<String, Map<String, String>> dataMap1 = combinedClass.getData(referenceFilePath, "ConFreight");
        Map<String, Map<String, String>> dataMap2 = combinedClass.getData(generatedFilePath, "Table_Data");

        String laneId = "1";



        if (!dataMap1.containsKey(laneId) || !dataMap2.containsKey(laneId)) {
            System.out.println("LaneID " + laneId + " not found in one or both data maps!");
            return;
        }


        if (dataMap1.containsKey(laneId) && dataMap2.containsKey(laneId)) {
            Map<String, String> rowData1 = dataMap1.get(laneId);
            Map<String, String> rowData2 = dataMap2.get(laneId);

            String actualOrigin1 = rowData1.get("Origin");
            String actualDestination1 = rowData1.get("Destination");

            String[] parts = combinedClass.getOriginDestination(laneId, dataMap2);
            if (parts.length == 2) {
                String actualOrigin2 = parts[0];
                String actualDestination2 = parts[1];

                if (actualOrigin1.equals(actualOrigin2) && actualDestination1.equals(actualDestination2)) {
                    System.out.println("Values match for LaneID " + laneId);
                    System.out.println("Actual Origin: " + actualOrigin1);
                    System.out.println("Actual Destination: " + actualDestination1);
                } else {
                    System.out.println("Values do not match for LaneID " + laneId);
                    System.out.println("Actual Origin 1: " + actualOrigin1 + ", Actual Origin 2: " + actualOrigin2);
                    System.out.println("Actual Destination 1: " + actualDestination1 + ", Actual Destination 2: " + actualDestination2);
                }
            } else {
                System.out.println("Error: The input string is not in the expected format.");
            }
        } else {
            System.out.println("LaneID " + laneId + " not found in one or both data maps!");
        }
    }

    private static void processAndPrintResults(List<List<String>> allTableData, List<List<String>> allSubheaderTableData, List<List<String>> oceansTableData, List<List<String>> originTableData, List<List<String>> destinationTableData) {
        // Headers to be used for unique key generation
        List<String> keyHeaders = Arrays.asList("Service Type", "Service Level", "Equipment Type", "LaneID", "Origin CFS", "Destination CFS", "Commodity Type", "isHeavyWeight", "isOverSize", "isPalletStackingAllowed", "IMO Classification Code");

        // Map to store unique key combinations and their corresponding rows
        Map<String, Map<String, List<List<String>>>> keyCombinationMap = new HashMap<>();

        // Generate unique keys and store rows
        for (List<List<String>> tableData : Arrays.asList(allTableData, allSubheaderTableData, oceansTableData, originTableData, destinationTableData)) {
            for (List<String> row : tableData) {
                StringBuilder keyBuilder = new StringBuilder();
                for (String header : keyHeaders) {
                    keyBuilder.append(row.get(keyHeaders.indexOf(header))).append("|");
                }
                String key = keyBuilder.toString();
                keyCombinationMap.putIfAbsent(key, new HashMap<>());
                keyCombinationMap.get(key).putIfAbsent("Sheet", new ArrayList<>());
                keyCombinationMap.get(key).get("Sheet").add(row);
            }
        }

        // Print results in the specified format
        for (Map.Entry<String, Map<String, List<List<String>>>> entry : keyCombinationMap.entrySet()) {
            String key = entry.getKey();
            Map<String, List<List<String>>> sheetRowsMap = entry.getValue();
            System.out.println("Key: " + key);
            for (String sheetName : sheetRowsMap.keySet()) {
                List<List<String>> rows = sheetRowsMap.get(sheetName);
                if (rows != null) {
                    System.out.println("Sheet name: " + sheetName);
                    System.out.println("Headers: " + String.join("\t", rows.get(0)));
                    for (String header : rows.get(0)) {
                        System.out.print(header + "\t");
                    }
                    System.out.println();
                    for (List<String> row : rows) {
                        for (String cell : row) {
                            System.out.print(cell + "\t");
                        }
                        System.out.println();
                    }
                    System.out.println();
                }
            }
        }
    }
}