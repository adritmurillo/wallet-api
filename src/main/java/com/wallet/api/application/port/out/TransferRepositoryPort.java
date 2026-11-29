package com.wallet.api.application.port.out;

import com.wallet.api.domain.model.Transfer;

import java.util.List;
import java.util.UUID;

public interface TransferRepositoryPort {
    Transfer findByIdempotencyKey(String idempotencyKey);
    void save(Transfer transfer);
    List<Transfer> findRecentByWalletId(UUID walletId);
}
