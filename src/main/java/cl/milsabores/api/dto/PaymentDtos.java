package cl.milsabores.api.dto;

import cl.milsabores.api.model.PaymentStatus;

public final class PaymentDtos {

    private PaymentDtos() {}

    public record PaymentStartResponse(
        Long paymentId,
        String token,
        String url,
        Long amount
    ) {}

    public record PaymentResultResponse(
        Long paymentId,
        Long orderId,
        Long amount,
        PaymentStatus status,
        String authorizationCode,
        Integer responseCode
    ) {}
}
