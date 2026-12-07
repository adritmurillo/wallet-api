package com.wallet.api.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ServiceBillTest {

    @Test
    void shouldMarkPendingBillAsPaid() {
        Instant now = Instant.parse("2026-12-04T20:00:00Z");
        ServiceBill bill = new ServiceBill(
                UUID.randomUUID(),
                "999888777",
                "Luz del Sur",
                "ELECTRICIDAD",
                "SUM-849201",
                new BigDecimal("85.50"),
                LocalDate.of(2026, 12, 15),
                false,
                null
        );

        ServiceBill paid = bill.markAsPaid(now);

        assertThat(paid.paid()).isTrue();
        assertThat(paid.paidAt()).isEqualTo(now);
        assertThat(paid.amount()).isEqualByComparingTo("85.50");
    }

    @Test
    void shouldRejectPayingAnAlreadyPaidBill() {
        Instant now = Instant.parse("2026-12-04T20:00:00Z");
        ServiceBill paidBill = new ServiceBill(
                UUID.randomUUID(),
                "999888777",
                "Sedapal",
                "AGUA",
                "NIS-330192",
                new BigDecimal("42.30"),
                LocalDate.of(2026, 12, 20),
                true,
                now
        );

        assertThatThrownBy(() -> paidBill.markAsPaid(now))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("pagado");
    }
}
