package com.turfmanagement.payment.client;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.turfmanagement.payment.exception.RazorpayPaymentException;

import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class RazorpayGatewayClient {

    @Value("${razorpay.key.id}")
    private String keyId;

    @Value("${razorpay.key.secret}")
    private String keySecret;

    @CircuitBreaker(name = "razorpayCB", fallbackMethod = "createOrderFallback")
    @Bulkhead(name = "razorpayBulkhead", fallbackMethod = "createOrderFallback")
    public Order createOrder(long amountInPaise, Long bookingId) throws RazorpayException {
        RazorpayClient razorpayClient = new RazorpayClient(keyId, keySecret);

        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", amountInPaise);
        orderRequest.put("currency", "INR");
        orderRequest.put("receipt", "booking_" + bookingId);

        return razorpayClient.orders.create(orderRequest);
    }

    @SuppressWarnings("unused")
    private Order createOrderFallback(long amountInPaise, Long bookingId, Throwable throwable) {
        log.error("Razorpay createOrder fallback triggered for bookingId={}: {}", bookingId, throwable.getMessage());
        throw new RazorpayPaymentException(
                "Razorpay payment gateway is temporarily unavailable: " + throwable.getMessage()
        );
    }
}
