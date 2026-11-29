package com.wallet.api.infrastructure.adapter.in.web;


import com.wallet.api.application.port.in.SendMoneyCommand;
import com.wallet.api.application.port.in.WalletUseCase;
import com.wallet.api.application.port.out.WalletRepositoryPort;
import com.wallet.api.domain.model.DestinationPlatform;
import com.wallet.api.domain.model.Transfer;
import com.wallet.api.domain.model.Wallet;
import com.wallet.api.infrastructure.adapter.out.persistence.WalletOnboardingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/wallets")
public class WalletController {
    private final WalletUseCase walletUseCase;
    private final WalletRepositoryPort walletRepositoryPort;
    private final WalletOnboardingService onboardingService;

    public WalletController(
            WalletUseCase walletUseCase,
            WalletRepositoryPort walletRepositoryPort,
            WalletOnboardingService onboardingService
    ){
        this.walletUseCase = walletUseCase;
        this.walletRepositoryPort = walletRepositoryPort;
        this.onboardingService = onboardingService;
    }

    @PostMapping("/otp")
    public ResponseEntity<Map<String, String>> sendOtp(@RequestBody Map<String, String> body){
        String phone = body.get("phoneNumber");
        String code = onboardingService.sendSmsOtp(phone);
        return ResponseEntity.ok(Map.of("phoneNumber", phone, "otpCode", code, "message", "Codigo OTP generado en Redis (valido por 3 minutos)"));
    }

    @PostMapping("/register")
    public ResponseEntity<Wallet> register(@RequestBody RegisterRequest request){
        Wallet created = onboardingService.registerNewAccount(
                request.phoneNumber,
                request.otpCode,
                request.documentType,
                request.documentNumber,
                request.ownerName,
                request.email,
                request.pinCode,
                request.confirmPinCode,
                request.accountType(),
                request.region()
        );
        return ResponseEntity.ok(created);
    }

    @PostMapping("/login")
    public ResponseEntity<Wallet> login(@RequestBody LoginRequest request){
        Wallet wallet = onboardingService.login(request.phoneNumber(), request.pinCode());
        return ResponseEntity.ok(wallet);
    }

    @GetMapping("/lookup/{phoneNumber}")
    public ResponseEntity<Map<String, String>> lookupRecipient(@PathVariable String phoneNumber){
        Wallet target = walletRepositoryPort.findByPhoneNumber(phoneNumber.trim());
        if (target == null) {
            throw new IllegalArgumentException("No existe una billetera asociada al numero: " + phoneNumber);
        }
        return ResponseEntity.ok(Map.of(
                "phoneNumber", target.phoneNumber(),
                "maskedPhoneNumber", target.maskedPhoneNumber(),
                "maskedOwnerName", target.maskedOwnerName()
        ));
    }

    @PostMapping("/transfers")
    public ResponseEntity<Transfer> transfer(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody TransferRequest request
    ) {
        SendMoneyCommand command = new SendMoneyCommand(
                idempotencyKey,
                request.senderPhoneNumber(),
                request.receiverPhoneNumber(),
                request.amount(),
                request.description(),
                request.destinationPlatform()
        );
        Transfer receipt = walletUseCase.sendMoney(command);
        return ResponseEntity.ok(receipt);
    }

    @GetMapping("/{phoneNumber}/transfers")
    public ResponseEntity<List<Transfer>> getTransfers(@PathVariable String phoneNumber) {
        return ResponseEntity.ok(walletUseCase.getRecentTransfers(phoneNumber));
    }

    @GetMapping
    public ResponseEntity<List<Wallet>> listWallets() {
        return ResponseEntity.ok(walletUseCase.listAllWallets());
    }

    public record LoginRequest(String phoneNumber, String pinCode) {}

    public record TransferRequest(
            String senderPhoneNumber,
            String receiverPhoneNumber,
            BigDecimal amount,
            String description,
            DestinationPlatform destinationPlatform
    ) {}

    public record RegisterRequest(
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
    ) {}
}
