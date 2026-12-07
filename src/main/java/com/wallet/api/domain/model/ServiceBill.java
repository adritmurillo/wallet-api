package com.wallet.api.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

public record ServiceBill(
        UUID id,
        String walletPhone,
        String companyName,
        String serviceCategory,
        String supplyNumber,
        BigDecimal amount,
        LocalDate dueDate,
        boolean paid,
        Instant paidAt
) {
    public ServiceBill{
        Objects.requireNonNull(id, "id no puede ser nulo.");
        if (walletPhone == null || walletPhone.isBlank()) {
            throw new IllegalArgumentException("walletPhone no puede ser nulo.");
        }
        if (companyName == null || companyName.isBlank()) {
            throw new IllegalArgumentException("companyName no puede ser nulo.");
        }
        if (serviceCategory == null || serviceCategory.isBlank()) {
            throw new IllegalArgumentException("serviceCategory no puede ser nulo.");
        }
        if (supplyNumber == null || supplyNumber.isBlank()) {
            throw new IllegalArgumentException("supplyNumber no puede ser nulo.");
        }
        Objects.requireNonNull(amount, "amount no puede ser nulo.");
        if (amount.compareTo(BigDecimal.ONE) < 0){
            throw new IllegalArgumentException("El monto minimo del recibo es S/1.00");
        }
        if (amount.scale() > 2){
            throw new IllegalArgumentException("El monto solo puede tener hasta 2 decimales");
        }
        Objects.requireNonNull(dueDate, "dueDate no puede ser nulo.");
    }

    public ServiceBill markAsPaid(Instant now) {
        Objects.requireNonNull(now, "now no puede ser nulo");
        if (this.paid){
            throw new IllegalArgumentException("Este recibo de " + companyName + "ya fue pagado anteriormente");
        }

        return new ServiceBill(
                this.id,
                this.walletPhone,
                this.companyName,
                this.serviceCategory,
                this.supplyNumber,
                this.amount,
                this.dueDate,
                true,
                now
        );
    }
}
