package com.wallet.api.application.port.out;

import com.wallet.api.domain.model.DestinationPlatform;

import java.math.BigDecimal;

public interface FraudCheckPort {
    void validateTransferRisk(
            String senderPhoneNumber,
            String receiverPhoneNumber,
            BigDecimal amount,
            DestinationPlatform destinationPlatform
    );
}
