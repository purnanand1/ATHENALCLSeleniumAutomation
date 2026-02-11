import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.*;


public class Combinedclass {

    public Map<String, Map<String, String>> getData(String excelFilePath, String sheetName) throws IOException {
        File file = new File(excelFilePath);
        if (!file.exists()) {
            System.out.println("File not found!");
            return Collections.emptyMap();
        }

        List<String> headers = new ArrayList<>();
        Map<String, Map<String, String>> dataMap = new HashMap<>();

        try (FileInputStream fileInputStream = new FileInputStream(file);
             XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream)) {

            int sheets = workbook.getNumberOfSheets();

            for (int i = 0; i < sheets; i++) {
                if (workbook.getSheetName(i).equalsIgnoreCase(sheetName)) {
                    XSSFSheet sheet = workbook.getSheetAt(i);

                    // Capture headers
                    Row headerRow = sheet.getRow(0);
                    Iterator<Cell> cellIterator = headerRow.cellIterator();
                    while (cellIterator.hasNext()) {
                        Cell cell = cellIterator.next();
                        headers.add(cell.getStringCellValue());
                    }
                    System.out.println("Headers: " + headers);

                    // Identify LaneID column
                    int laneIdColumn = headers.indexOf("Lane ID");
                    if (laneIdColumn == -1) {
                        System.out.println("Lane ID column not found!");
                        return Collections.emptyMap();
                    }

                    // Capture data
                    for (int j = 1; j <= sheet.getLastRowNum(); j++) {
                        Row row = sheet.getRow(j);
                        if (row != null) {
                            Cell laneIdCell = row.getCell(laneIdColumn);
                            if (laneIdCell != null) {
                                String laneId = "";
                                if (laneIdCell.getCellType() == CellType.STRING) {
                                    laneId = laneIdCell.getStringCellValue().trim();
                                } else if (laneIdCell.getCellType() == CellType.NUMERIC) {
                                    laneId = String.valueOf((int) laneIdCell.getNumericCellValue()).trim();
                                }
                                System.out.println("Processing Lane ID: " + laneId);

                                Map<String, String> rowData = new HashMap<>();
                                for (int k = 0; k < headers.size(); k++) {
                                    Cell cell = row.getCell(k);
                                    if (cell != null) {
                                        rowData.put(headers.get(k), cell.toString().trim());
                                    } else {
                                        rowData.put(headers.get(k), "");
                                    }
                                }
                                dataMap.put(laneId, rowData);
                            }
                        }
                    }
                }
            }
        }
        return dataMap;
    }

    public String[] getOriginDestination(String laneId, Map<String, Map<String, String>> dataMap) {
        if (dataMap.containsKey(laneId)) {
            Map<String, String> rowData = dataMap.get(laneId);
            String originDestination = rowData.get("Origin & Destination");
            String delimiter = " - ";
            return originDestination.split(delimiter);
        }
        return new String[0];
    }
}