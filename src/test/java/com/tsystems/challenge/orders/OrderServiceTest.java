package com.tsystems.challenge.orders;

import com.tsystems.challenge.orders.domain.Order;
import com.tsystems.challenge.orders.domain.OrderStatus;
import com.tsystems.challenge.orders.dto.CreateOrderRequest;
import com.tsystems.challenge.orders.dto.PriceQuoteResponse;
import com.tsystems.challenge.orders.repository.InMemoryOrderRepository;
import com.tsystems.challenge.orders.service.OrderService;
import com.tsystems.challenge.orders.service.PricingApiClient;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrderServiceTest {

    @Test
    void createsAndConfirmsAnOrderUsingPricingApi() {
        PricingApiClient pricingApiClient = mock(PricingApiClient.class);
        when(pricingApiClient.fetchPrice(anyString(), anyString(), anyString()))
                .thenReturn(new PriceQuoteResponse("q-1", "SKU-1001", "DE", new BigDecimal("10.00"), "EUR", "2026-12-31T23:59:59Z"));

        OrderService service = new OrderService(
                new InMemoryOrderRepository(),
                pricingApiClient
        );

        Order order = service.create(new CreateOrderRequest(
                "customer-42",
                "SKU-1001",
                2,
                "DE",
                "EUR"
        ));

        assertThat(order.status()).isEqualTo(OrderStatus.CONFIRMED);
    }
}