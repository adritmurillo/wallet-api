package com.wallet.api.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Wallet (
        UUID id,
        String phoneNumber,
        String ownerName,
        BigDecimal balance,
        Instant createdAt
){
    public Wallet{
        Objects.requireNonNull(id, "id no puede ser nulo.");
        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new IllegalArgumentException("phoneNumber no puede ser nulo.");
        }
        if (ownerName == null || ownerName.isBlank()) {
            throw new IllegalArgumentException("ownerName no puede ser nulo.");
        }
        Objects.requireNonNull(balance, "balance no puede ser nulo.");
        if (balance.compareTo(BigDecimal.ZERO) < 0){
            throw new IllegalArgumentException("balance no puede ser negativo.");
        }
        Objects.requireNonNull(createdAt, "createdAt no puede ser nulo.");
    }

    public Wallet debit(BigDecimal amount){
        validatePositiveAmount(amount);
        if (this.balance.compareTo(amount) < 0){
            throw new IllegalArgumentException("Saldo insuficiente para realizar la transferencia");
        }
        BigDecimal newBalance = this.balance.subtract(amount);
        return new Wallet(this.id, this.phoneNumber, this.ownerName, newBalance, this.createdAt);
    }

    public Wallet credit(BigDecimal amount){
        validatePositiveAmount(amount);
        BigDecimal newBalance = this.balance.add(amount);
        return new Wallet(this.id, this.phoneNumber, this.ownerName, newBalance, this.createdAt);
    }

    public String maskedPhoneNumber(){
        String clean = phoneNumber.trim();
        if (clean.length() <= 3){
            return clean;
        }
        String lastThreeDigit = clean.substring(clean.length() - 3);
        return "*** *** " + lastThreeDigit;
    }

    public String maskedOwnerName(){
        String[] words = ownerName.trim().split("\\s+");
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < words.length; i++) {
            String word = words[i];
            if (i > 0){
                result.append(' ');
            }
            if (word.length() <= 3){
                result.append(word);
            } else {
                String firstThree = word.substring(0, 3);
                String asterisks = "*".repeat(word.length() - 3);
                result.append(firstThree).append(asterisks);
            }
        }

        return result.toString();
    }

    private void validatePositiveAmount(BigDecimal amount){
        Objects.requireNonNull(amount, "amount no puede ser nulo.");
        if (amount.compareTo(BigDecimal.ONE) < 0){
            throw new IllegalArgumentException("El monto minimo a transferir debe ser 1.");
        }
        if (amount.scale() >  2){
            throw new IllegalArgumentException("El monto solo puede tener hasta 2 decimales");
        }
    }
}
