import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public class dataprovider {

    @Test(dataProvider = "logindataprovider",dataProviderClass = customdataprovider.class)

    public void logintest(String email,String pass )

    {

         System.out.println(email+"              "+pass);
    }








}



