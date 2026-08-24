package com.tsystems.challenge.orders;

import com.tsystems.challenge.orders.domain.Order;
import com.tsystems.challenge.orders.domain.OrderStatus;
import com.tsystems.challenge.orders.dto.CreateOrderRequest;
import com.tsystems.challenge.orders.dto.PriceQuoteResponse;
import com.tsystems.challenge.orders.repository.InMemoryOrderRepository;
import com.tsystems.challenge.orders.service.OrderService;
import com.tsystems.challenge.orders.service.PricingApiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class OrderServiceTest {

    private PricingApiClient pricingApiClient;
    private OrderService service;

    @BeforeEach
    void setUp() {
        pricingApiClient = mock(PricingApiClient.class);
        service = new OrderService(new InMemoryOrderRepository(), pricingApiClient);
    }

    @Test
    void createsAndConfirmsAnOrderUsingPricingApi() {
        when(pricingApiClient.fetchPrice(anyString(), anyString(), anyString()))
                .thenReturn(new PriceQuoteResponse("q-1", "SKU-1001", "DE", new BigDecimal("10.00"), "EUR", "2026-12-31T23:59:59Z"));

        Order order = service.create(new CreateOrderRequest("customer-42", "SKU-1001", 2, "DE", "EUR"));

        assertThat(order.status()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.unitPrice()).isEqualTo(new BigDecimal("10.00"));
    }

    @Test
    void marksOrderAsFailedWhenPricingApiReturns4xxError() {
        when(pricingApiClient.fetchPrice(anyString(), anyString(), anyString()))
                .thenThrow(new HttpClientErrorException(HttpStatus.NOT_FOUND));

        Order order = service.create(new CreateOrderRequest("customer-42", "invalid-prod", 1, "DE", "EUR"));

        assertThat(order.status()).isEqualTo(OrderStatus.PRICING_FAILED);
        assertThat(order.unitPrice()).isNull();
    }

    @Test
    void marksOrderAsPendingWhenPricingApiThrowsGenericException() {
        when(pricingApiClient.fetchPrice(anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("API offline"));

        Order order = service.create(new CreateOrderRequest("customer-42", "SKU-1001", 1, "DE", "EUR"));

        assertThat(order.status()).isEqualTo(OrderStatus.PENDING_PRICING);
        assertThat(order.unitPrice()).isNull();
    }

    @Test
    void retriesPricingSuccessfullyForPendingOrder() {
        when(pricingApiClient.fetchPrice(anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("API offline"))
                .thenReturn(new PriceQuoteResponse("q-2", "SKU-1001", "DE", new BigDecimal("15.00"), "EUR", "2026-12-31T23:59:59Z"));

        Order order = service.create(new CreateOrderRequest("customer-42", "SKU-1001", 1, "DE", "EUR"));
        assertThat(order.status()).isEqualTo(OrderStatus.PENDING_PRICING);

        Order retriedOrder = service.retryPricing(order.id());

        assertThat(retriedOrder.status()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(retriedOrder.unitPrice()).isEqualTo(new BigDecimal("15.00"));
    }
}