import org.testng.Assert;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;




@Listeners(customlisteners.class)

public class class2 {
    public class2() {
    }

    @Test(
            priority = 1
    )
    void setup() {
        System.out.println("opening browser");
    }

    @Test(
            priority = 2
    )
    void login() {
        System.out.println("this is search customer test");

        Assert.assertTrue(true);
    }

    @Test(
            priority = 3
    )
    void teardown() {
        System.out.println("closing brower");
    }
}
