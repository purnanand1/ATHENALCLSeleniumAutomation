import org.testng.annotations.DataProvider;

public class customdataprovider {


    @DataProvider(name = "logindataprovider")
    public Object[][] getData() {

        Object[][] data = {{"abc@gmail.com", "abc"}, {"xyz@gmail.com", "XYZ"}, {"acd@gmail.com", "ACD"}};
        return data ;

    }
}
