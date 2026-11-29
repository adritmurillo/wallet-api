package com.wallet.api.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public record Transfer(
        UUID id,
        String idempotencyKey,
        UUID senderWalletId,
        UUID receiverWalletId,
        BigDecimal amount,
        String description,
        DestinationPlatform destinationPlatform,
        String operationNumber,
        String securityCode,
        TransferStatus status,
        Instant createdAt
) {
    public Transfer{
        Objects.requireNonNull(id, "id no puede ser nulo.");
        if (idempotencyKey == null || idempotencyKey.isBlank()){
            throw new IllegalArgumentException("idempotencyKey no puede ser nulo o vacio");
        }

        Objects.requireNonNull(senderWalletId, "senderWalletId no puede ser nulo.");
        Objects.requireNonNull(receiverWalletId, "receiverWalletId no puede ser nulo.");

        if (senderWalletId.equals(receiverWalletId)){
            throw new IllegalArgumentException("No puedes transferirte dinero a tu propia billetera");
        }

        Objects.requireNonNull(amount, "amount no puede ser nulo.");
        if (amount.compareTo(BigDecimal.ONE) < 0){
            throw new IllegalArgumentException("El monto minimo de la transferencia debe ser S/1");
        }
        if (amount.scale() > 2){
            throw new IllegalArgumentException("El monto solo puede tener hasta 2 decimales");
        }

        description = (description == null) ? "" : description.trim();
        destinationPlatform = (destinationPlatform == null) ? DestinationPlatform.YAPE : destinationPlatform;

        if (operationNumber == null || operationNumber.isBlank()){
            throw new IllegalArgumentException("operationNumber no puede ser nulo o vacio");
        }

        if (securityCode == null ||securityCode.isBlank()){
            throw new IllegalArgumentException("securityCode no puede ser nulo o vacio");
        }

        Objects.requireNonNull(status, "status no puede ser nulo.");
        Objects.requireNonNull(createdAt, "createdAt no puede ser nulo.");
    }

    public static Transfer createCompleted(
            String idempotencyKey,
            UUID senderWalletId,
            UUID receiverWalletId,
            BigDecimal amount,
            String description,
            DestinationPlatform destinationPlatform,
            Instant now
    ){
        return new Transfer(
                UUID.randomUUID(),
                idempotencyKey.trim(),
                senderWalletId,
                receiverWalletId,
                amount,
                description,
                destinationPlatform,
                generateRandomDigits(8),
                generateRandomDigits(3),
                TransferStatus.COMPLETED,
                now
        );

    }

    private static String generateRandomDigits(int length){
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < length; i++){
            int randomDigit = ThreadLocalRandom.current().nextInt(10);
            digits.append(randomDigit);
        }
        return digits.toString();
    }

}
