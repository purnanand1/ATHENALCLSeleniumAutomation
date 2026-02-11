import org.apache.poi.ss.usermodel.*;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;


public class AppendExcel {

    public static void appendSubheaderToTable(String tableFilePath, String subheaderFilePath) {
        try (FileInputStream tableFile = new FileInputStream(tableFilePath);
             Workbook tableWorkbook = WorkbookFactory.create(tableFile);
             FileInputStream subheaderFile = new FileInputStream(subheaderFilePath);
             Workbook subheaderWorkbook = WorkbookFactory.create(subheaderFile);
             FileOutputStream outputStream = new FileOutputStream(tableFilePath)) {

            Sheet tableSheet = tableWorkbook.getSheetAt(0);
            Sheet subheaderSheet = subheaderWorkbook.getSheetAt(0);

            // Get the last column number in the table sheet
            int lastColumnNum = tableSheet.getRow(0).getLastCellNum();

            // Append subheader data to the table sheet
            for (int i = 0; i <= subheaderSheet.getLastRowNum(); i++) {
                Row subheaderRow = subheaderSheet.getRow(i);
                Row tableRow = tableSheet.getRow(i); // Get existing row in table sheet

                if (tableRow == null) {
                    tableRow = tableSheet.createRow(i); // Create new row if it doesn't exist
                }

                if (subheaderRow != null) {
                    for (int j = 0; j < subheaderRow.getLastCellNum(); j++) {
                        Cell subheaderCell = subheaderRow.getCell(j);
                        Cell tableCell = tableRow.createCell(lastColumnNum + j);
                        if (subheaderCell != null) {
                            switch (subheaderCell.getCellType()) {
                                case STRING:
                                    tableCell.setCellValue(subheaderCell.getStringCellValue());
                                    break;
                                case NUMERIC:
                                    tableCell.setCellValue(subheaderCell.getNumericCellValue());
                                    break;
                                case BOOLEAN:
                                    tableCell.setCellValue(subheaderCell.getBooleanCellValue());
                                    break;
                                case FORMULA:
                                    tableCell.setCellFormula(subheaderCell.getCellFormula());
                                    break;
                                default:
                                    break;
                            }
                        }
                    }
                }
            }

            tableWorkbook.write(outputStream);

        } catch (IOException e) {
            System.err.println("Error processing the Excel files: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        appendSubheaderToTable("excel1.xlsx", "excel2.xlsx");
    }
}
