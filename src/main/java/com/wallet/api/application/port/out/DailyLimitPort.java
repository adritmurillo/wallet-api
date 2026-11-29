package com.wallet.api.application.port.out;

import java.math.BigDecimal;

public interface DailyLimitPort {
    void validateAndRecordDailyLimit(String senderPhoneNumber, BigDecimal amount);
}