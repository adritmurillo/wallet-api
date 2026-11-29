package com.wallet.api.infrastructure.adapter.out.cache;

import com.wallet.api.application.port.out.DailyLimitPort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;

@Component
public class RedisDailyLimitAdapter implements DailyLimitPort {
    private static final BigDecimal DAILY_LIMIT = new BigDecimal("500.00");
    private static final ZoneId LIMA_ZONE = ZoneId.of("America/Lima");

    private final StringRedisTemplate redisTemplate;

    public RedisDailyLimitAdapter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void validateAndRecordDailyLimit(String senderPhoneNumber, BigDecimal amount) {
        LocalDate todayInLima = LocalDate.now(LIMA_ZONE);
        String redisKey = "wallet:daily-limit:" + todayInLima + ":" + senderPhoneNumber;

        String storedValue = redisTemplate.opsForValue().get(redisKey);
        BigDecimal currentDailyTotal = (storedValue == null) ? BigDecimal.ZERO : new BigDecimal(storedValue);

        BigDecimal newDailyTotal = currentDailyTotal.add(amount);

        if (newDailyTotal.compareTo(DAILY_LIMIT) > 0){
            BigDecimal remaining = DAILY_LIMIT.subtract(currentDailyTotal);
            throw new IllegalArgumentException(
                    "Superaste el limite diario de S/500.00. Hoy solo te queda disponible: S/ " + remaining
            );
        }

        redisTemplate.opsForValue().set(redisKey, newDailyTotal.toPlainString(), Duration.ofHours(24));
    }
}
