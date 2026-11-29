package com.wallet.api.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransferTest {

    private static final Instant NOW = Instant.parse("2026-11-27T18:00:00Z");

    @Test
    void shouldCreateCompletedTransferWithOperationAndSecurityCodes() {
        UUID senderId = UUID.randomUUID();
        UUID receiverId = UUID.randomUUID();

        Transfer transfer = Transfer.createCompleted(
                " yape-001 ",
                senderId,
                receiverId,
                new BigDecimal("15.21"),
                " Almuerzo ",
                DestinationPlatform.PLIN,
                NOW
        );

        assertThat(transfer.id()).isNotNull();
        assertThat(transfer.idempotencyKey()).isEqualTo("yape-001");
        assertThat(transfer.destinationPlatform()).isEqualTo(DestinationPlatform.PLIN);
        assertThat(transfer.operationNumber()).hasSize(8);
        assertThat(transfer.securityCode()).hasSize(3);
        assertThat(transfer.status()).isEqualTo(TransferStatus.COMPLETED);
    }

    @Test
    void shouldRejectSelfTransfer() {
        UUID sameWalletId = UUID.randomUUID();

        assertThatThrownBy(() -> Transfer.createCompleted(
                "yape-002",
                sameWalletId,
                sameWalletId,
                new BigDecimal("10.00"),
                "Autoyapeo",
                DestinationPlatform.YAPE,
                NOW
        ))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
