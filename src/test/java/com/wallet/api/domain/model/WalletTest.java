package com.wallet.api.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WalletTest {

    private static final Instant NOW = Instant.parse("2026-11-27T18:00:00Z");

    @Test
    void shouldDebitAndCreditBalanceCorrectly() {
        Wallet sender = new Wallet(UUID.randomUUID(), "999888777", "Joaquin Tumba", new BigDecimal("100.00"), NOW);
        Wallet receiver = new Wallet(UUID.randomUUID(), "911222333", "Maria Lopez", new BigDecimal("50.00"), NOW);

        Wallet updatedSender = sender.debit(new BigDecimal("25.50"));
        Wallet updatedReceiver = receiver.credit(new BigDecimal("25.50"));

        assertThat(updatedSender.balance()).isEqualByComparingTo("74.50");
        assertThat(updatedReceiver.balance()).isEqualByComparingTo("75.50");
        assertThat(receiver.maskedPhoneNumber()).isEqualTo("*** *** 333");
        assertThat(receiver.maskedOwnerName()).isEqualTo("Mar** Lop**");
    }

    @Test
    void shouldRejectDebitWhenBalanceIsInsufficient() {
        Wallet wallet = new Wallet(UUID.randomUUID(), "999888777", "Joaquin", new BigDecimal("20.00"), NOW);

        assertThatThrownBy(() -> wallet.debit(new BigDecimal("25.00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Saldo insuficiente");
    }

    @Test
    void shouldRejectAmountLessThanOneSolOrWithMoreThanTwoDecimals() {
        Wallet wallet = new Wallet(UUID.randomUUID(), "999888777", "Joaquin", new BigDecimal("100.00"), NOW);

        assertThatThrownBy(() -> wallet.debit(new BigDecimal("0.50")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> wallet.debit(new BigDecimal("1.221")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
