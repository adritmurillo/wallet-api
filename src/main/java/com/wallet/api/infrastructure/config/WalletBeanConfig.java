package com.wallet.api.infrastructure.config;


import com.wallet.api.application.port.in.WalletUseCase;
import com.wallet.api.application.port.out.DailyLimitPort;
import com.wallet.api.application.port.out.FraudCheckPort;
import com.wallet.api.application.port.out.TransferRepositoryPort;
import com.wallet.api.application.port.out.WalletRepositoryPort;
import com.wallet.api.application.usecase.WalletService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WalletBeanConfig {
    @Bean
    public WalletUseCase walletUseCase(
            WalletRepositoryPort walletRepositoryPort,
            TransferRepositoryPort transferRepositoryPort,
            DailyLimitPort dailyLimitPort,
            FraudCheckPort fraudCheckPort
    ){
        return new WalletService(walletRepositoryPort, transferRepositoryPort, dailyLimitPort, fraudCheckPort);
    }
}
