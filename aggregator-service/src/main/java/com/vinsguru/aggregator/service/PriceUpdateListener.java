package com.vinsguru.aggregator.service;

import com.vinsguru.aggregator.dto.PriceUpdateDto;
import com.vinsguru.stock.PriceUpdate;
import io.grpc.stub.StreamObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyEmitter;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@Service
public class PriceUpdateListener implements StreamObserver<PriceUpdate> {
    private static final Logger LOGGER = LoggerFactory.getLogger(PriceUpdateListener.class);
    private final Set<SseEmitter> emitters = Collections.synchronizedSet(new HashSet<>());
    private final long sseTimeout; // ms

    public PriceUpdateListener(@Value("${sse.timeout:300000}") long sseTimeout) { // 5 min
        this.sseTimeout = sseTimeout;
    }

    public SseEmitter createEmitter() {
        var emitter = new SseEmitter(sseTimeout);
        this.emitters.add(emitter);

        // periodically clean up the set
        emitter.onTimeout(() -> this.emitters.remove(emitter));
        emitter.onError(e -> this.emitters.remove(emitter));

        return emitter;
    }

    @Override
    public void onNext(PriceUpdate priceUpdate) {
        var dto = new PriceUpdateDto(priceUpdate.getTicker().name(), priceUpdate.getPrice());
        // inform all emitters & remove any hanging emitter
        this.emitters.removeIf(emitter -> !this.send(emitter, dto));
    }

    @Override
    public void onError(Throwable throwable) {
        LOGGER.error("Streaming error {}", throwable.getMessage());
        this.emitters.forEach(emitter -> emitter.completeWithError(throwable));
        this.emitters.clear();
    }

    @Override
    public void onCompleted() {
        LOGGER.error("Completing");
        this.emitters.forEach(ResponseBodyEmitter::complete);
        this.emitters.clear();
    }

    private boolean send(SseEmitter emitter, Object o) {
        try {
            emitter.send(o);
        } catch (IOException e) {
            LOGGER.warn("sse error {}", e.getMessage());
            return false;
        }
        return true;
    }
}
