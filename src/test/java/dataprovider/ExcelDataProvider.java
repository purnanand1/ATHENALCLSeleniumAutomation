package dataprovider;



import com.maersk.lcl.models.TestConfig;
import dataprovider.ExcelPOJOReader;
import org.testng.annotations.DataProvider;

import java.lang.reflect.Method;

public class ExcelDataProvider {

    // You can keep your absolute path OR switch to resources path.
    // For now, using your absolute path:
    private static final String FILE_PATH =
            "C:\\Users\\PTH174\\OneDrive - Maersk Group\\personal data\\Selenium\\TestNG Test Data.xlsx";

    private static final String SHEET = "TestCasedata";

    /**
     * Returns ALL rows as TestConfig objects (good for suite runs).
     */
    @DataProvider(name = "AllConfigs")
    public Object[][] allConfigs() {
        return ExcelPOJOReader.readAll(FILE_PATH, SHEET);
    }

    /**
     * Returns exactly ONE row that matches the case number embedded
     * in the test method name.
     *
     * Examples of accepted method names:
     *  testCase_1, testCase_2, tc1, TC_6, myTest_10
     * (first number found in method name is used)
     */
    @DataProvider(name = "ConfigByCaseNo")
    public Object[][] configByCaseNo(Method method) {
        String methodName = method.getName();
        String digits = extractFirstDigits(methodName);
        if (digits == null) {
            throw new IllegalArgumentException("No case number found in method name: " + methodName +
                    ". Expected something like testCase_1, tc2, myTest_10");
        }

        TestConfig cfg = ExcelPOJOReader.getByCaseNo(FILE_PATH, SHEET, digits);
        if (cfg == null) {
            throw new IllegalArgumentException("No row found in Excel for Test case NO = " + digits);
        }

        return new Object[][] { { cfg } };
    }

    private String extractFirstDigits(String text) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (Character.isDigit(ch)) {
                sb.append(ch);
                // keep reading in case of multi-digit like "10"
                while (i + 1 < text.length() && Character.isDigit(text.charAt(i + 1))) {
                    sb.append(text.charAt(++i));
                }
                break;
            }
        }
        return sb.length() == 0 ? null : sb.toString();
    }
}
