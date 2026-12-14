package cl.milsabores.api.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.util.Map;

@Service
public class WebpayClient {

    private final RestClient client;

    public WebpayClient(
        @Value("${app.webpay.commerce-code:}") String commerceCode,
        @Value("${app.webpay.api-key:}") String apiKey
    ) {
        var factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10000);
        factory.setReadTimeout(15000);

        this.client = RestClient.builder()
            .requestFactory(factory)
            .baseUrl("https://webpay3gint.transbank.cl")
            .defaultHeader("Tbk-Api-Key-Id", commerceCode)
            .defaultHeader("Tbk-Api-Key-Secret", apiKey)
            .defaultHeader("Content-Type", "application/json")
            .build();
    }

    public JsonNode create(
        String buyOrder,
        String sessionId,
        long amount,
        String returnUrl
    ) {
        return client.post()
            .uri("/rswebpaytransaction/api/webpay/v1.2/transactions")
            .body(Map.of(
                "buy_order", buyOrder,
                "session_id", sessionId,
                "amount", amount,
                "return_url", returnUrl
            ))
            .retrieve()
            .body(JsonNode.class);
    }

    public JsonNode commit(String token) {
        return client.put()
            .uri("/rswebpaytransaction/api/webpay/v1.2/transactions/{token}", token)
            .retrieve()
            .body(JsonNode.class);
    }

    public JsonNode status(String token) {
        return client.get()
            .uri("/rswebpaytransaction/api/webpay/v1.2/transactions/{token}", token)
            .retrieve()
            .body(JsonNode.class);
    }
}
