package com.wallet.api.application.usecase;

import com.wallet.api.application.port.in.SendMoneyCommand;
import com.wallet.api.application.port.in.WalletUseCase;
import com.wallet.api.application.port.out.DailyLimitPort;
import com.wallet.api.application.port.out.FraudCheckPort;
import com.wallet.api.application.port.out.TransferRepositoryPort;
import com.wallet.api.application.port.out.WalletRepositoryPort;
import com.wallet.api.domain.model.Transfer;
import com.wallet.api.domain.model.Wallet;

import java.time.Instant;
import java.util.List;

public class WalletService implements WalletUseCase {
    private final WalletRepositoryPort walletRepositoryPort;
    private final TransferRepositoryPort transferRepositoryPort;
    private final DailyLimitPort dailyLimitPort;
    private final FraudCheckPort fraudCheckPort;

    public WalletService(
            WalletRepositoryPort walletRepositoryPort,
            TransferRepositoryPort transferRepositoryPort,
            DailyLimitPort dailyLimitPort,
            FraudCheckPort fraudCheckPort
    ){
        this.walletRepositoryPort = walletRepositoryPort;
        this.transferRepositoryPort = transferRepositoryPort;
        this.dailyLimitPort = dailyLimitPort;
        this.fraudCheckPort = fraudCheckPort;
    }

    @Override
    public Transfer sendMoney(SendMoneyCommand command) {
        Transfer existingTransfer = transferRepositoryPort.findByIdempotencyKey(command.idempotencyKey().trim());
        if (existingTransfer != null) {
            return existingTransfer;
        }

        Wallet sender = walletRepositoryPort.findByPhoneNumber(command.senderPhoneNumber().trim());
        if (sender == null) {
            throw new IllegalArgumentException("La billetera de origen no existe: " +  command.senderPhoneNumber());
        }

        Wallet receiver = walletRepositoryPort.findByPhoneNumber(command.receiverPhoneNumber().trim());
        if (receiver == null) {
            throw new IllegalArgumentException("El nùmero destino no tiene una billetera registrada: " +  command.receiverPhoneNumber());
        }

        Wallet updatedSender = sender.debit(command.amount());
        Wallet updatedReceiver = receiver.credit(command.amount());

        fraudCheckPort.validateTransferRisk(
                sender.phoneNumber(),
                receiver.phoneNumber(),
                command.amount(),
                command.destinationPlatform()
        );

        dailyLimitPort.validateAndRecordDailyLimit(sender.phoneNumber(), command.amount());

        Transfer transfer = Transfer.createCompleted(
                command.idempotencyKey(),
                sender.id(),
                receiver.id(),
                command.amount(),
                command.description(),
                command.destinationPlatform(),
                Instant.now()
        );

        walletRepositoryPort.updateBalances(updatedSender, updatedReceiver);
        transferRepositoryPort.save(transfer);

        return transfer;
    }

    @Override
    public List<Wallet> listAllWallets() {
        return walletRepositoryPort.findAll();
    }

    @Override
    public List<Transfer> getRecentTransfers(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new IllegalArgumentException("El celular es obligatorio");
        }
        Wallet wallet = walletRepositoryPort.findByPhoneNumber(phoneNumber.trim());
        if (wallet == null) {
            throw new IllegalArgumentException("No existe una billetera para el numero: " +  phoneNumber);
        }
        return transferRepositoryPort.findRecentByWalletId(wallet.id());
    }
}
