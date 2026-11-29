package com.wallet.api.infrastructure.adapter.out.persistence;


import com.wallet.api.domain.model.Wallet;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class WalletOnboardingService {
    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;
    private final PostgresWalletRepositoryAdapter walletRepository;

    public WalletOnboardingService(
            JdbcTemplate jdbcTemplate,
            StringRedisTemplate redisTemplate,
            PostgresWalletRepositoryAdapter walletRepository
    ){
        this.jdbcTemplate = jdbcTemplate;
        this.redisTemplate = redisTemplate;
        this.walletRepository = walletRepository;
    }

    public String sendSmsOtp(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isBlank()){
            throw new IllegalArgumentException("Por favor ingresar un numero de celular valido");
        }
        String cleanPhone = phoneNumber.trim();
        if (walletRepository.findByPhoneNumber(cleanPhone) != null){
            throw new IllegalArgumentException("Este numero de celular ya tiene una cuenta registrada");
        }

        String otpCode = generateSixDigits();
        String redisKey = "wallet:otp:"  + cleanPhone;

        redisTemplate.opsForValue().set(redisKey, otpCode, Duration.ofMinutes(3));
        return otpCode;
    }

    public Wallet registerNewAccount(
            String phoneNumber,
            String otpCode,
            String documentType,
            String documentNumber,
            String ownerName,
            String email,
            String pinCode,
            String confirmPinCode,
            String accountType,
            String region
    ){
        String cleanPhone = phoneNumber.trim();
        String redisKey = "wallet:otp:" + cleanPhone;

        String savedOtp = redisTemplate.opsForValue().get(redisKey);
        if (savedOtp == null){
            throw new IllegalArgumentException("El codigo SMS expiro o no fue solicitado. Pide uno nuevo");
        }
        if (!savedOtp.equals(otpCode.trim())){
            throw new IllegalArgumentException("El codigo ingresado es incorrecto");
        }
        if (pinCode == null ||pinCode.trim().length() != 6){
            throw new IllegalArgumentException("Tu clave de acceso debe tener exactamente 6 digitos");
        }
        if (!pinCode.trim().equals(confirmPinCode)){
            throw new IllegalArgumentException("Las claves de 6 digitos no coinciden");
        }

        redisTemplate.delete(redisKey);

        UUID newId = UUID.randomUUID();
        Instant now = Instant.now();
        BigDecimal welcomeBalance = new BigDecimal("100");

        String sql = """
                    INSERT INTO wallets (
                        id, phone_number, owner_name, balance, created_at,
                        document_type, document_number, email, pin_code, account_type, region
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """;
        jdbcTemplate.update(
                sql,
                newId,
                cleanPhone,
                ownerName.trim(),
                welcomeBalance,
                Timestamp.from(now),
                documentType.trim(),
                documentNumber.trim(),
                email.trim(),
                pinCode.trim(),
                accountType.trim(),
                region.trim()
        );

        return new Wallet(newId, cleanPhone, ownerName.trim(), welcomeBalance, now);
    }

    public Wallet login(String phoneNumber, String pinCode){
        if (phoneNumber == null || pinCode == null){
            throw new IllegalArgumentException("Debes ingresar tu celular y tu clave de 6 digitos");
        }

        String sql = "SELECT pin_code FROM wallets WHERE phone_number = ?";
        List<String> pins = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString("pin_code"), phoneNumber.trim());

        if (pins.isEmpty()){
            throw new IllegalArgumentException("No existe una cuenta con ese numero de celular");
        }

        String savedPin = pins.get(0);
        if (!savedPin.equals(pinCode.trim())){
            throw new IllegalArgumentException("Clave de 6 digitos incorrecta");
        }

        return walletRepository.findByPhoneNumber(phoneNumber.trim());
    }

    
    private String generateSixDigits(){
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 6; i++){
            code.append(ThreadLocalRandom.current().nextInt(10));
        }
        return code.toString();
    }

}
