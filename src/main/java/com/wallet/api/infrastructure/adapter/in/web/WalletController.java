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
import com.wallet.api.domain.model.ServiceBill;
import com.wallet.api.infrastructure.adapter.out.persistence.ServiceBillService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/wallets")
public class WalletController {
    private final WalletUseCase walletUseCase;
    private final WalletRepositoryPort walletRepositoryPort;
    private final WalletOnboardingService onboardingService;
    private final ServiceBillService serviceBillService;


    public WalletController(
            WalletUseCase walletUseCase,
            WalletRepositoryPort walletRepositoryPort,
            WalletOnboardingService onboardingService,
            ServiceBillService serviceBillService
    ){
        this.walletUseCase = walletUseCase;
        this.walletRepositoryPort = walletRepositoryPort;
        this.onboardingService = onboardingService;
        this.serviceBillService = serviceBillService;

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

    @GetMapping("/{phoneNumber}/bills")
    public ResponseEntity<List<ServiceBill>> getBills(@PathVariable String phoneNumber) {
        return ResponseEntity.ok(serviceBillService.getBillsByPhone(phoneNumber));
    }

    @GetMapping("/bills/lookup")
    public ResponseEntity<List<ServiceBill>> lookupBills(
            @RequestParam String company,
            @RequestParam String service,
            @RequestParam String code
    ) {
        return ResponseEntity.ok(serviceBillService.findPendingByCompanyAndCode(company, service, code));
    }

    @PostMapping("/{phoneNumber}/bills/{billId}/pay")
    public ResponseEntity<ServiceBill> payBill(
            @PathVariable String phoneNumber,
            @PathVariable UUID billId
    ) {
        return ResponseEntity.ok(serviceBillService.payBill(phoneNumber, billId));
    }

    @GetMapping("/{phoneNumber}/qr")
    public ResponseEntity<Map<String, String>> generateQr(
            @PathVariable String phoneNumber,
            @RequestParam(required = false) BigDecimal amount
    ) {
        Wallet wallet = walletRepositoryPort.findByPhoneNumber(phoneNumber.trim());
        if (wallet == null) {
            throw new IllegalArgumentException("No existe una billetera asociada al numero: " + phoneNumber);
        }

        String amountText = "";
        if (amount != null) {
            if (amount.compareTo(BigDecimal.ONE) < 0 || amount.scale() > 2) {
                throw new IllegalArgumentException("El monto del QR debe ser minimo S/1.00 y maximo 2 decimales");
            }
            amountText = amount.toPlainString();
        }

        String qrPayload = "NOVAPAY|" + wallet.phoneNumber() + "|" + wallet.ownerName() + "|" + amountText;

        return ResponseEntity.ok(Map.of(
                "phoneNumber", wallet.phoneNumber(),
                "ownerName", wallet.ownerName(),
                "amount", amountText,
                "qrPayload", qrPayload
        ));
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
