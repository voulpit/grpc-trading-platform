package com.vinsguru.aggregator.service;

import com.vinsguru.stock.StockPriceRequest;
import com.vinsguru.stock.StockPriceResponse;
import com.vinsguru.stock.StockServiceGrpc;
import com.vinsguru.user.StockTradeRequest;
import com.vinsguru.user.StockTradeResponse;
import com.vinsguru.user.UserServiceGrpc;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Service;

@Service
public class TradeService {
    @GrpcClient("user-service")
    private UserServiceGrpc.UserServiceBlockingStub userStub;

    @GrpcClient("stock-service")
    private StockServiceGrpc.StockServiceBlockingStub stockStub;

    public StockTradeResponse trade(StockTradeRequest request) {
        // verify the price sent in the request by the user, against stock-service real prices
        StockPriceRequest priceRequest = StockPriceRequest.newBuilder()
                .setTicker(request.getTicker())
                .build();
        StockPriceResponse priceResponse = this.stockStub.getStockPrice(priceRequest);
        StockTradeRequest tradeRequest = request.toBuilder().setPrice(priceResponse.getPrice()).build(); // override price
        return this.userStub.tradeStock(tradeRequest);
    }
}
