package cl.milsabores.api.controller;

import cl.milsabores.api.dto.ApiDtos.CreateOrderRequest;
import cl.milsabores.api.dto.PaymentDtos.*;
import cl.milsabores.api.model.AppUser;
import cl.milsabores.api.service.PaymentService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService payments;
    private final String frontendUrl;

    public PaymentController(
        PaymentService payments,
        @Value("${app.webpay.frontend-url}") String frontendUrl
    ) {
        this.payments = payments;
        this.frontendUrl = frontendUrl;
    }

    @PostMapping("/start")
    public PaymentStartResponse start(
        @Valid @RequestBody CreateOrderRequest request,
        @AuthenticationPrincipal AppUser customer
    ) {
        return payments.start(request, customer);
    }

    @GetMapping("/{id}")
    public PaymentResultResponse get(
        @PathVariable Long id,
        @AuthenticationPrincipal AppUser customer
    ) {
        return payments.get(id, customer);
    }

    @RequestMapping(
        value = "/return",
        method = {RequestMethod.GET, RequestMethod.POST}
    )
    public ResponseEntity<Void> paymentReturn(
        @RequestParam(value = "token_ws", required = false)
        String token
    ) {
        String destination = frontendUrl + "/pago/resultado";

        if (token != null && !token.isBlank()) {
            var result = payments.confirm(token);
            destination += "?paymentId=" + result.paymentId();
        } else {
            destination += "?status=interrupted";
        }

        return ResponseEntity.status(HttpStatus.SEE_OTHER)
            .location(URI.create(destination))
            .build();
    }
}
