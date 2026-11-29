package com.wallet.api.application.port.in;

import com.wallet.api.domain.model.DestinationPlatform;

import java.math.BigDecimal;
import java.util.Objects;

public record SendMoneyCommand(
        String idempotencyKey,
        String senderPhoneNumber,
        String receiverPhoneNumber,
        BigDecimal amount,
        String description,
        DestinationPlatform destinationPlatform
) {
    public SendMoneyCommand{
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("idempotencyKey es obligatorio");
        }
        if (senderPhoneNumber == null || senderPhoneNumber.isBlank()) {
            throw new IllegalArgumentException("El celular de origen es obligatorio");
        }
        if (receiverPhoneNumber == null || receiverPhoneNumber.isBlank()) {
            throw new IllegalArgumentException("El celular de destino es obligatorio");
        }
        if (senderPhoneNumber.trim().equals(receiverPhoneNumber.trim())) {
            throw new IllegalArgumentException("No puedes transferirte a tu propio numero de celular");
        }
        Objects.requireNonNull(amount, "El monto es obligatorio");
        if (amount.compareTo(BigDecimal.ONE) < 0){
            throw new IllegalArgumentException("El monto de transferencia debe ser mìnimo de 1 sol");
        }
        if (amount.scale() > 2){
            throw new IllegalArgumentException("El monto solo debe tener 2 decimales");
        }
        destinationPlatform = (destinationPlatform == null) ? DestinationPlatform.YAPE :  destinationPlatform;
    }
}