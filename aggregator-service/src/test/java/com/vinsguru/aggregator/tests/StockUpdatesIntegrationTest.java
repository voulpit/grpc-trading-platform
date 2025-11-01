package com.vinsguru.aggregator.tests;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vinsguru.aggregator.dto.PriceUpdateDto;
import com.vinsguru.aggregator.tests.mockservice.StockMockService;
import com.vinsguru.common.Ticker;
import net.devh.boot.grpc.server.service.GrpcService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.test.annotation.DirtiesContext;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@DirtiesContext
@SpringBootTest(properties = {
        "grpc.server.port=-1",
        "grpc.server.in-process-name=integration-test",
        "grpc.client.stock-service.address=in-process:integration-test",
}, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class StockUpdatesIntegrationTest {
    private static final String STOCK_ENDPOINT = "http://localhost:%d/stock/updates";

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper mapper;

    @Test
    public void test_getStockUpdates() {
        List<PriceUpdateDto> list = this.restTemplate.execute(
                STOCK_ENDPOINT.formatted(port),
                HttpMethod.GET,
                null,
                this::extractResponse);

        Assertions.assertEquals(5, list.size());
        Assertions.assertEquals(Ticker.AMAZON.name(), list.getFirst().ticker());
        Assertions.assertEquals(1, list.getFirst().price());
    }

    private List<PriceUpdateDto> extractResponse(ClientHttpResponse clientHttpResponse) {
        var list = new ArrayList<PriceUpdateDto>();
        try (var reader = new BufferedReader(new InputStreamReader(clientHttpResponse.getBody()))) {
            String line;
            while (Objects.nonNull(line = reader.readLine())) {
                if (!line.isEmpty()) {
                    var dto = mapper.readValue(line.substring("data:".length()), PriceUpdateDto.class);
                    list.add(dto);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    @TestConfiguration
    static class TestConfig {

        @GrpcService
        public StockMockService stockMockService() {
            return new StockMockService();
        }
    }
}
