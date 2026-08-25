package com.example.optools;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class HealthEndpointTest {

    @LocalServerPort
    private int port;

    private RestTestClient client() {
        return RestTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void healthEndpointIsUp() {
        client().get().uri("/actuator/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("UP");
    }

    @Test
    void nonHealthActuatorEndpointsRequireLoginFirst() {
        // 加了 Spring Security 之後，未登入呼叫 /actuator/env 會先被導去登入
        // （302），而不是直接看到「找不到這個 endpoint」的 404——兩者都達到
        // 「拿不到內容」的效果，但認證擋在前面是更嚴格的一層防護。
        client().get().uri("/actuator/env")
                .exchange()
                .expectStatus().is3xxRedirection();
    }
}
