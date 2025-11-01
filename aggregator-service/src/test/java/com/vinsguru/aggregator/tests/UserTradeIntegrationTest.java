package com.vinsguru.aggregator.tests;

import com.vinsguru.aggregator.tests.mockservice.StockMockService;
import com.vinsguru.aggregator.tests.mockservice.UserMockService;
import com.vinsguru.common.Ticker;
import com.vinsguru.user.StockTradeRequest;
import com.vinsguru.user.StockTradeResponse;
import com.vinsguru.user.TradeAction;
import com.vinsguru.user.UserInformation;
import net.devh.boot.grpc.server.service.GrpcService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;

@DirtiesContext
@SpringBootTest(properties = {
        "grpc.server.port=-1",
        "grpc.server.in-process-name=integration-test",
        "grpc.client.user-service.address=in-process:integration-test",
        "grpc.client.stock-service.address=in-process:integration-test",
}, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class UserTradeIntegrationTest { // will be acting like a server, because the aggregator-server is a client for user-service and trade-service
    private static final String USER_INFORMATION_ENDPOINT = "http://localhost:%d/user/%d";
    private static final String TRADE_ENDPOINT = "http://localhost:%d/trade";

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    public void test_userInfo() {
        var url = USER_INFORMATION_ENDPOINT.formatted(port, 1);

        var response = this.restTemplate.getForEntity(url, UserInformation.class);

        Assertions.assertTrue(response.getStatusCode().is2xxSuccessful());
        var user = response.getBody();
        Assertions.assertNotNull(user);
        Assertions.assertEquals(1, user.getUserId());
        Assertions.assertEquals("integration-test", user.getName());
        Assertions.assertEquals(100, user.getBalance());
    }

    @Test
    public void test_unknownUser() {
        var url = USER_INFORMATION_ENDPOINT.formatted(port, 2);

        var response = this.restTemplate.getForEntity(url, UserInformation.class);

        Assertions.assertTrue(response.getStatusCode().is4xxClientError());
        var user = response.getBody();
        Assertions.assertNull(user);
    }

    @Test
    public void test_trade() {
        var url = TRADE_ENDPOINT.formatted(port);
        var tradeRequest = StockTradeRequest.newBuilder()
                .setUserId(1)
                .setTicker(Ticker.AMAZON)
                .setPrice(10)
                .setQuantity(2)
                .setAction(TradeAction.BUY)
                .build();

        var response = this.restTemplate.postForEntity(url, tradeRequest, StockTradeResponse.class);

        Assertions.assertTrue(response.getStatusCode().is2xxSuccessful());
        var tradeResponse = response.getBody();
        Assertions.assertNotNull(tradeResponse);
        Assertions.assertEquals(0, tradeResponse.getBalance());
        Assertions.assertEquals(15, tradeResponse.getPrice()); // overwritten by stock-service
        Assertions.assertEquals(1000, tradeResponse.getTotalPrice());
        Assertions.assertEquals(tradeRequest.getUserId(), tradeResponse.getUserId());
        Assertions.assertEquals(tradeRequest.getTicker(), tradeResponse.getTicker()); // etc
    }

    @TestConfiguration
    static class TestConfig {

        @GrpcService
        public StockMockService stockMockService() {
            return new StockMockService();
        }

        @GrpcService
        public UserMockService userMockService() {
            return new UserMockService();
        }
    }
}
