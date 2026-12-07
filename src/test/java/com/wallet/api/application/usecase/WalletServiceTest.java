package com.wallet.api.application.usecase;

import com.wallet.api.application.port.in.SendMoneyCommand;
import com.wallet.api.application.port.out.DailyLimitPort;
import com.wallet.api.application.port.out.FraudCheckPort;
import com.wallet.api.application.port.out.TransferRepositoryPort;
import com.wallet.api.application.port.out.WalletRepositoryPort;
import com.wallet.api.domain.model.DestinationPlatform;
import com.wallet.api.domain.model.Transfer;
import com.wallet.api.domain.model.Wallet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WalletServiceTest {

    private Map<String, Wallet> walletsByPhone;
    private Map<String, Transfer> transfersByKey;
    private BigDecimal dailyAccumulated;
    private WalletService walletService;

    @BeforeEach
    void setUp() {
        Instant now = Instant.parse("2026-11-28T15:00:00Z");
        walletsByPhone = new HashMap<>();
        walletsByPhone.put("999888777", new Wallet(UUID.randomUUID(), "999888777", "Joaquin Tumba", new BigDecimal("1000.00"), now));
        walletsByPhone.put("911222333", new Wallet(UUID.randomUUID(), "911222333", "Maria Lopez", new BigDecimal("100.00"), now));

        transfersByKey = new HashMap<>();
        dailyAccumulated = BigDecimal.ZERO;

        WalletRepositoryPort walletPort = new WalletRepositoryPort() {
            @Override
            public Wallet findByPhoneNumber(String phoneNumber) {
                return walletsByPhone.get(phoneNumber);
            }

            @Override
            public void updateBalances(Wallet senderWallet, Wallet receiverWallet) {
                walletsByPhone.put(senderWallet.phoneNumber(), senderWallet);
                walletsByPhone.put(receiverWallet.phoneNumber(), receiverWallet);
            }

            @Override
            public List<Wallet> findAll() {
                return new ArrayList<>(walletsByPhone.values());
            }
        };

        TransferRepositoryPort transferPort = new TransferRepositoryPort() {
            @Override
            public Transfer findByIdempotencyKey(String idempotencyKey) {
                return transfersByKey.get(idempotencyKey);
            }

            @Override
            public void save(Transfer transfer) {
                transfersByKey.put(transfer.idempotencyKey(), transfer);
            }

            @Override
            public List<Transfer> findRecentByWalletId(UUID walletId) {
                return new ArrayList<>(transfersByKey.values());
            }
        };

        DailyLimitPort dailyLimitPort = (senderPhone, amount) -> {
            BigDecimal nextTotal = dailyAccumulated.add(amount);
            if (nextTotal.compareTo(new BigDecimal("500.00")) > 0) {
                throw new IllegalArgumentException("Has superado el límite diario de S/ 500.00");
            }
            dailyAccumulated = nextTotal;
        };

        FraudCheckPort fraudCheckPort = (sender, receiver, amount, platform) -> {
            // Aprobado por defecto en tests unitarios
        };

        walletService = new WalletService(walletPort, transferPort, dailyLimitPort, fraudCheckPort);
    }

    @Test
    void shouldTransferMoneyAndBeIdempotentOnDoubleClick() {
        SendMoneyCommand cmd = new SendMoneyCommand(
                "yape-100",
                "999888777",
                "911222333",
                new BigDecimal("50.25"),
                "Cena",
                DestinationPlatform.YAPE
        );

        Transfer first = walletService.sendMoney(cmd);
        Transfer second = walletService.sendMoney(cmd); // Doble clic con mismo idempotencyKey

        assertThat(first.id()).isEqualTo(second.id());
        assertThat(walletsByPhone.get("999888777").balance()).isEqualByComparingTo("949.75");
        assertThat(walletsByPhone.get("911222333").balance()).isEqualByComparingTo("150.25");
    }

    @Test
    void shouldBlockTransferWhenDailyLimitIsExceeded() {
        SendMoneyCommand cmd1 = new SendMoneyCommand("k1", "999888777", "911222333", new BigDecimal("300.00"), "Pago 1", DestinationPlatform.YAPE);
        SendMoneyCommand cmd2 = new SendMoneyCommand("k2", "999888777", "911222333", new BigDecimal("250.00"), "Pago 2", DestinationPlatform.PLIN);

        walletService.sendMoney(cmd1);

        assertThatThrownBy(() -> walletService.sendMoney(cmd2))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("500.00");
    }
}
