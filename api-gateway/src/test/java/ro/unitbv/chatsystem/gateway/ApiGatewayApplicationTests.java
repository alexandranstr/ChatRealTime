package ro.unitbv.chatsystem.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "jwt.secret=test-secret-test-secret-test-secret-1234")
class ApiGatewayApplicationTests {

    @Test
    void contextLoads() {
    }

}
