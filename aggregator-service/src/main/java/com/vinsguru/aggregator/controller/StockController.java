package com.vinsguru.aggregator.controller;

import com.google.common.util.concurrent.Uninterruptibles;
import com.vinsguru.aggregator.service.PriceUpdateListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("stock")
public class StockController {

    @Autowired
    private PriceUpdateListener priceUpdateListener;

    @GetMapping(value = "updates", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter getPriceUpdates() {
        return priceUpdateListener.createEmitter();
    }

    //--------------------- Not the actual implementation, just for demo purposes
    // verify on http://localhost:8080/stock/updates
    //@GetMapping(value = "updates", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter priceUpdates() { // SseEmitter = a streaming response
        SseEmitter emitter = new SseEmitter();
        Runnable runnable = () -> {
            for (int i=0; i<5; i++) {
                Uninterruptibles.sleepUninterruptibly(1, TimeUnit.SECONDS);
                try {
                    emitter.send("hello-" + i);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
            emitter.complete();
        };
        Thread.ofVirtual().start(runnable);
        return emitter;
    }
}
