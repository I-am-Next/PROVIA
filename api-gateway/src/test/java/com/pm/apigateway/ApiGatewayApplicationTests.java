package com.pm.apigateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "jwt.secret=provia-test-secret-key-at-least-32-characters",
        "jwt.issuer=provia-auth",
        "jwt.audience=provia-api"
})
class ApiGatewayApplicationTests {

    @Test
    void contextLoads() {
    }
}
