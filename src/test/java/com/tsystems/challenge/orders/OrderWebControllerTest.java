package com.tsystems.challenge.orders;

import com.tsystems.challenge.orders.domain.Order;
import com.tsystems.challenge.orders.dto.CreateOrderRequest;
import com.tsystems.challenge.orders.dto.PriceQuoteResponse;
import com.tsystems.challenge.orders.service.OrderService;
import com.tsystems.challenge.orders.service.PricingApiClient;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.HttpClientErrorException;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class OrderWebControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderService orderService;

    @MockitoBean
    private PricingApiClient pricingApiClient;

    @Test
    void rendersTheOrderDashboard() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("orders"))
                .andExpect(content().string(Matchers.containsString("International Order Service")))
                .andExpect(content().string(Matchers.containsString("Create an order")));
    }

    @Test
    void createsAnOrderFromTheHtmlForm() throws Exception {
        when(pricingApiClient.fetchPrice(anyString(), anyString(), anyString()))
                .thenReturn(new PriceQuoteResponse("q-1", "SKU-1001", "DE", new BigDecimal("19.99"), "EUR", "2026-12-31T23:59:59Z"));

        mockMvc.perform(post("/ui/orders")
                        .param("customerId", "customer-web")
                        .param("productId", "SKU-1001")
                        .param("quantity", "2")
                        .param("country", "DE")
                        .param("currency", "EUR"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", Matchers.startsWith("/?created=")));
    }

    @Test
    void retriesPricingFromUiEndpoint() throws Exception {
        // Encadeamento: 1ª chamada lança 404 (salva PRICING_FAILED), 2ª chamada reprocessa com sucesso
        when(pricingApiClient.fetchPrice(anyString(), anyString(), anyString()))
                .thenThrow(new HttpClientErrorException(HttpStatus.NOT_FOUND))
                .thenReturn(new PriceQuoteResponse("q-2", "SKU-1001", "DE", new BigDecimal("10.00"), "EUR", "2026-12-31T23:59:59Z"));

        Order failedOrder = orderService.create(new CreateOrderRequest("customer-1", "SKU-1001", 1, "DE", "EUR"));

        mockMvc.perform(post("/ui/orders/" + failedOrder.id() + "/retry"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", "/"));
    }
}