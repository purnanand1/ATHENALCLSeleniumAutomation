import org.apache.xmlbeans.impl.xb.xsdschema.Public;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;


public class customlisteners implements ITestListener {

    public void onStart(ITestContext arg)
    {

      System.out.println("Test Suite started ..."+arg.getName());
    }


    public void onFinish(ITestContext arg)
    {

        System.out.println("Test Suite finished..."+arg.getName());
    }


    public void onTestStart(ITestResult result)
    {

        System.out.println("Test started ..."+result.getName());
    }

    public void onTestSuccess(ITestResult result)
    {

        System.out.println("Test Passed ..."+result.getName());
    }

    public void onTestSkipped(ITestResult result)
    {

        System.out.println("Test skipped ..."+result.getName());
    }


}
