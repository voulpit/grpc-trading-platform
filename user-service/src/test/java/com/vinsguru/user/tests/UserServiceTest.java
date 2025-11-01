package com.vinsguru.user.tests;

import com.vinsguru.common.Ticker;
import com.vinsguru.user.*;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = { // override some properties during the test
        "grpc.server.port=-1", // Don’t open a TCP port. Instead, run the gRPC server in-process (within the same JVM).
        "grpc.server.in-process-name=integration-test", // Give this in-process gRPC server a name
        "grpc.client.user-service.address=in-process:integration-test" // Tell the test client stub to connect to that in-process server by name, instead of a real address like localhost:9090
        // Because both the client and the server run inside the same test JVM — much faster and isolated.
})
public class UserServiceTest { // this  acts like a client
    @GrpcClient("user-service")
    private UserServiceGrpc.UserServiceBlockingStub stub;

    @Test
    void test_getUserInfo() {
        var request = UserInformationRequest.newBuilder()
                .setUserId(1)
                .build();

        var response = this.stub.getUserInformation(request);

        Assertions.assertEquals(10000, response.getBalance());
        Assertions.assertEquals("Petri", response.getName());
        Assertions.assertTrue(response.getHoldingsList().isEmpty());
    }

    @Test
    void test_unknownUser() {
        var request = UserInformationRequest.newBuilder()
                .setUserId(5)
                .build();

        var ex = Assertions.assertThrows(StatusRuntimeException.class, () -> this.stub.getUserInformation(request));

        Assertions.assertEquals(Status.Code.NOT_FOUND, ex.getStatus().getCode());
    }

    @Test
    void test_unknownTicker_buy() {
        var request = StockTradeRequest.newBuilder()
                .setUserId(1)
                .setTicker(Ticker.UNKNOWN)
                .setAction(TradeAction.BUY)
                .setPrice(100)
                .setQuantity(1)
                .build();

        var ex = Assertions.assertThrows(StatusRuntimeException.class, () -> this.stub.tradeStock(request));

        Assertions.assertEquals(Status.Code.INVALID_ARGUMENT, ex.getStatus().getCode());
    }

    @Test
    void test_insufficientShares_sell() {
        var request = StockTradeRequest.newBuilder()
                .setUserId(2)
                .setTicker(Ticker.MICROSOFT)
                .setAction(TradeAction.SELL)
                .setPrice(1000)
                .setQuantity(1)
                .build();

        var ex = Assertions.assertThrows(StatusRuntimeException.class, () -> this.stub.tradeStock(request));

        Assertions.assertEquals(Status.Code.FAILED_PRECONDITION, ex.getStatus().getCode());
    }

    @Test
    void test_insufficientFunds_buy() {
        var request = StockTradeRequest.newBuilder()
                .setUserId(3)
                .setTicker(Ticker.AMAZON)
                .setAction(TradeAction.BUY)
                .setPrice(101)
                .setQuantity(1)
                .build();

        var ex = Assertions.assertThrows(StatusRuntimeException.class, () -> this.stub.tradeStock(request));

        Assertions.assertEquals(Status.Code.FAILED_PRECONDITION, ex.getStatus().getCode());
    }

    @Test
    void test_buyAndSell() {
        // buy
        var buyRequest = StockTradeRequest.newBuilder()
                .setUserId(3)
                .setTicker(Ticker.APPLE)
                .setAction(TradeAction.BUY)
                .setPrice(30)
                .setQuantity(2)
                .build();
        StockTradeResponse buyResponse = stub.tradeStock(buyRequest);

        // validate balance
        Assertions.assertEquals(40, buyResponse.getBalance());

        // check holding
        var userInfoRequest = UserInformationRequest.newBuilder()
                .setUserId(3)
                .build();
        UserInformation userInfoResponse = this.stub.getUserInformation(userInfoRequest);
        Assertions.assertEquals(1, userInfoResponse.getHoldingsList().size());
        Assertions.assertEquals(Ticker.APPLE, userInfoResponse.getHoldingsList().getFirst().getTicker());
        Assertions.assertEquals(2, userInfoResponse.getHoldingsList().getFirst().getQuantity());

        // sell
        var sellRequest = StockTradeRequest.newBuilder()
                .setUserId(3)
                .setTicker(Ticker.APPLE)
                .setAction(TradeAction.SELL)
                .setPrice(40)
                .setQuantity(2)
                .build();
        StockTradeResponse sellResponse = stub.tradeStock(sellRequest);

        // validate balance
        Assertions.assertEquals(120, sellResponse.getBalance()); // yay! Chitibus made a profit of 20 lei!
    }
}
