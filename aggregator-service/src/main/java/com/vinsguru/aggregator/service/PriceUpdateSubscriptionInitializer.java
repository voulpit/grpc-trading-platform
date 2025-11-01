package com.vinsguru.aggregator.service;

import com.google.protobuf.Empty;
import com.vinsguru.stock.StockServiceGrpc;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Service;

@Service
public class PriceUpdateSubscriptionInitializer implements CommandLineRunner {
    @GrpcClient("stock-service")
    private StockServiceGrpc.StockServiceStub stockStub;

    @Autowired
    private PriceUpdateListener priceUpdateListener;

    @Override
    public void run(String... args) {
        // we start calling the stock-service for price updates, providing an observer for the responses
        this.stockStub
                .withWaitForReady()
                .getPriceUpdates(Empty.getDefaultInstance(), priceUpdateListener);
    }
}
