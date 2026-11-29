package com.wallet.api.application.port.in;

import com.wallet.api.domain.model.Transfer;
import com.wallet.api.domain.model.Wallet;

import java.util.List;

public interface WalletUseCase {
    Transfer sendMoney(SendMoneyCommand command);
    List<Wallet> listAllWallets();
    List<Transfer> getRecentTransfers(String phoneNumber);
}
