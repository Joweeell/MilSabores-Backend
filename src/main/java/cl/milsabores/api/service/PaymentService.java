package cl.milsabores.api.service;

import cl.milsabores.api.dto.ApiDtos.CreateOrderRequest;
import cl.milsabores.api.dto.PaymentDtos.*;
import cl.milsabores.api.exception.ApiException;
import cl.milsabores.api.model.*;
import cl.milsabores.api.repository.*;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository payments;
    private final OrderRepository orders;
    private final StoreService store;
    private final PaymentAmountService amounts;
    private final WebpayClient webpay;
    private final String returnUrl;

    public PaymentService(
        PaymentRepository payments,
        OrderRepository orders,
        StoreService store,
        PaymentAmountService amounts,
        WebpayClient webpay,
        @Value("${app.webpay.return-url}") String returnUrl
    ) {
        this.payments = payments;
        this.orders = orders;
        this.store = store;
        this.amounts = amounts;
        this.webpay = webpay;
        this.returnUrl = returnUrl;
    }

    @Transactional
    public PaymentStartResponse start(
        CreateOrderRequest request,
        AppUser customer
    ) {
        long amount = amounts.calculate(request);

        var created = store.createOrder(request, customer);

        CustomerOrder order = orders.findById(created.id())
            .orElseThrow();

        if (order.getTotal().longValueExact() != amount) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "El monto del pedido ha cambiado."
            );
        }

        order.setStatus(OrderStatus.AWAITING_PAYMENT);

        Payment payment = new Payment();
        payment.customer = customer;
        payment.order = order;
        payment.amount = amount;

        payment.buyOrder = "MS-" +
            UUID.randomUUID().toString()
                .replace("-", "").substring(0, 23);

        payment.sessionId = UUID.randomUUID().toString();

        JsonNode response;

        try {
            response = webpay.create(
                payment.buyOrder,
                payment.sessionId,
                payment.amount,
                returnUrl
            );
        } catch (RestClientException ex) {
            throw new ApiException(
                HttpStatus.BAD_GATEWAY,
                "No fue posible iniciar Webpay."
            );
        }

        if (response == null ||
            response.path("token").asText("").isBlank() ||
            response.path("url").asText("").isBlank()) {
            throw new ApiException(
                HttpStatus.BAD_GATEWAY,
                "Respuesta de Webpay invalida."
            );
        }

        payment.token = response.path("token").asText();
        payment.status = PaymentStatus.PENDING;

        payments.save(payment);

        return new PaymentStartResponse(
            payment.id,
            payment.token,
            response.path("url").asText(),
            payment.amount
        );
    }

    @Transactional
    public PaymentResultResponse confirm(String token) {

        Payment payment = payments.findByTokenForUpdate(token)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "Transaccion no encontrada."
            ));

        if (payment.status == PaymentStatus.AUTHORIZED ||
            payment.status == PaymentStatus.REJECTED ||
            payment.status == PaymentStatus.CANCELLED) {
            return result(payment);
        }

        JsonNode response;

        try {
            response = webpay.commit(token);
        } catch (RestClientException ex) {
            try {
                response = webpay.status(token);
            } catch (RestClientException statusError) {
                payment.status = PaymentStatus.ERROR;
                return result(payment);
            }
        }

        if (response == null) {
            payment.status = PaymentStatus.ERROR;
            return result(payment);
        }

        boolean valid =
            payment.buyOrder.equals(
                response.path("buy_order").asText()
            ) &&
            payment.sessionId.equals(
                response.path("session_id").asText()
            ) &&
            response.path("amount").isNumber() &&
            response.path("amount").decimalValue().compareTo(
                java.math.BigDecimal.valueOf(payment.amount)
            ) == 0;

        if (!valid) {
            payment.status = PaymentStatus.ERROR;
            return result(payment);
        }

        String status = response.path("status").asText();

        int code = response.path("response_code")
            .asInt(-999);

        payment.responseCode = code;

        if ("AUTHORIZED".equals(status) && code == 0) {

            if (payment.order.getStatus() !=
                OrderStatus.AWAITING_PAYMENT) {
                payment.status = PaymentStatus.ERROR;
                return result(payment);
            }

            payment.status = PaymentStatus.AUTHORIZED;
            payment.authorizationCode =
                response.path("authorization_code").asText();

            payment.paidAt = Instant.now();

            payment.order.setStatus(OrderStatus.CONFIRMED);

        } else if ("FAILED".equals(status)) {

            if (payment.order.getStatus() ==
                OrderStatus.AWAITING_PAYMENT) {

                payment.order.getItems().forEach(item ->
                    item.getProduct().setStock(
                        item.getProduct().getStock() +
                        item.getQuantity()
                    )
                );

                payment.order.setStatus(OrderStatus.CANCELLED);
            }

            payment.status = PaymentStatus.REJECTED;

        } else {
            payment.status = PaymentStatus.ERROR;
        }

        return result(payment);
    }

    @Transactional
    public PaymentResultResponse get(
        Long id,
        AppUser customer
    ) {
        Payment payment = payments
            .findByIdAndCustomerId(id, customer.getId())
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "Pago no encontrado."
            ));

        if (payment.status == PaymentStatus.PENDING ||
            payment.status == PaymentStatus.ERROR) {
            return confirm(payment.token);
        }

        return result(payment);
    }

    private PaymentResultResponse result(Payment payment) {
        return new PaymentResultResponse(
            payment.id,
            payment.order.getId(),
            payment.amount,
            payment.status,
            payment.authorizationCode,
            payment.responseCode
        );
    }
}
