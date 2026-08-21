package com.tsystems.challenge.orders.service;

import com.tsystems.challenge.orders.dto.PriceQuoteResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PricingApiClient {

    private final RestClient restClient;

    public PricingApiClient(@Value("${pricing.api.base-url:http://localhost:8090}") String baseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    public PriceQuoteResponse fetchPrice(String productId, String country, String currency) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/v1/prices/{productId}")
                        .queryParam("country", country)
                        .queryParam("currency", currency)
                        .build(productId))
                .retrieve()
                .body(PriceQuoteResponse.class);
    }
}