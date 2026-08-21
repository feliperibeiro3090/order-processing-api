package com.tsystems.challenge.orders.service;

import com.tsystems.challenge.orders.domain.Order;
import com.tsystems.challenge.orders.domain.OrderStatus;
import com.tsystems.challenge.orders.dto.CreateOrderRequest;
import com.tsystems.challenge.orders.dto.PriceQuoteResponse;
import com.tsystems.challenge.orders.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {
    private final OrderRepository orderRepository;
    private final PricingApiClient pricingApiClient;
    private final Clock clock;

    @Autowired
    public OrderService(OrderRepository orderRepository, PricingApiClient pricingApiClient) {
        this(orderRepository, pricingApiClient, Clock.systemUTC());
    }

    OrderService(OrderRepository orderRepository, PricingApiClient pricingApiClient, Clock clock) {
        this.orderRepository = orderRepository;
        this.pricingApiClient = pricingApiClient;
        this.clock = clock;
    }

    public Order create(CreateOrderRequest request) {
        BigDecimal unitPrice = null;
        BigDecimal totalPrice = null;
        OrderStatus status;

        try {
            PriceQuoteResponse quote = pricingApiClient.fetchPrice(
                    request.productId(),
                    request.country(),
                    request.currency()
            );
            unitPrice = quote.amount();
            totalPrice = unitPrice.multiply(BigDecimal.valueOf(request.quantity()));
            status = OrderStatus.CONFIRMED;

        } catch (HttpStatusCodeException e) {
            if (e.getStatusCode().is4xxClientError()) {
                status = OrderStatus.PRICING_FAILED;
            } else {
                status = OrderStatus.PENDING_PRICING;
            }
        } catch (Exception e) {
            status = OrderStatus.PENDING_PRICING;
        }

        Order order = new Order(
                UUID.randomUUID(),
                request.customerId(),
                request.productId(),
                request.quantity(),
                request.country(),
                request.currency(),
                unitPrice,
                totalPrice,
                status,
                Instant.now(clock)
        );

        return orderRepository.save(order);
    }

    public Order get(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
    }

    public List<Order> list() {
        return orderRepository.findAll();
    }

    public Order retryPricing(UUID id) {
        Order order = get(id);

        if (order.status() == OrderStatus.CONFIRMED) {
            return order;
        }

        try {
            PriceQuoteResponse quote = pricingApiClient.fetchPrice(
                    order.productId(),
                    order.country(),
                    order.currency()
            );

            BigDecimal unitPrice = quote.amount();
            BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(order.quantity()));

            Order updatedOrder = new Order(
                    order.id(),
                    order.customerId(),
                    order.productId(),
                    order.quantity(),
                    order.country(),
                    order.currency(),
                    unitPrice,
                    totalPrice,
                    OrderStatus.CONFIRMED,
                    order.createdAt()
            );

            return orderRepository.save(updatedOrder);

        } catch (HttpStatusCodeException e) {
            if (e.getStatusCode().is4xxClientError()) {
                Order failedOrder = new Order(
                        order.id(),
                        order.customerId(),
                        order.productId(),
                        order.quantity(),
                        order.country(),
                        order.currency(),
                        order.unitPrice(),
                        order.totalPrice(),
                        OrderStatus.PRICING_FAILED,
                        order.createdAt()
                );
                return orderRepository.save(failedOrder);
            }
            return order;
        } catch (Exception e) {
            return order;
        }
    }
}