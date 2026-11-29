package com.wallet.api.application.port.out;

import com.wallet.api.domain.model.Wallet;

import java.util.List;

public interface WalletRepositoryPort {
    Wallet findByPhoneNumber(String phoneNumber);
    void updateBalances(Wallet senderWallet, Wallet receiverWallet);
    List<Wallet> findAll();
}
