package com.wallet.api.infrastructure.adapter.out.http;

import com.wallet.api.application.port.out.FraudCheckPort;
import com.wallet.api.domain.model.DestinationPlatform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Component
public class PythonFraudEngineAdapter implements FraudCheckPort {
    private static final Logger log = LoggerFactory.getLogger(PythonFraudEngineAdapter.class);
    private final RestClient restClient;


    public PythonFraudEngineAdapter(
            @Value("${app.fraud-engine.url:http://localhost:8001}") String fraudEngineUrl
    ){
        this.restClient = RestClient.builder()
                .baseUrl(fraudEngineUrl)
                .build();
    }

    @Override
    public void validateTransferRisk(String senderPhoneNumber, String receiverPhoneNumber, BigDecimal amount, DestinationPlatform destinationPlatform) {
        Map<String, Object> payload = Map.of(
                "sender_phone", senderPhoneNumber,
                "receiver_phone",  receiverPhoneNumber,
                "amount", amount,
                "destination_platform", destinationPlatform.name()
        );

        try {
            FraudCheckResponse response = restClient.post()
                    .uri("/api/fraud/evaluate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(FraudCheckResponse.class);
            if (response != null && !response.approved()){
                String details = String.join(", ", response.reasons());
                throw new IllegalArgumentException(
                        "Operacion bloqueada por Motor Antifraude Python (Riesgo " + response.risk_score() + "/100): " + details
                );
            }
        } catch (RestClientException ex){
            log.warn("Motor antifraude Python no disponible ({}). Aplicando fallback seguro.", ex.getMessage());
        }

    }

    public record FraudCheckResponse(
            boolean approved,
            int risk_score,
            String decision,
            List<String> reasons
    ){

    }
}
