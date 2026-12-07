package com.wallet.api.infrastructure.adapter.out.persistence;


import com.wallet.api.domain.model.ServiceBill;
import com.wallet.api.domain.model.Wallet;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ServiceBillService {
    private final JdbcTemplate jdbcTemplate;
    private final PostgresWalletRepositoryAdapter walletRepository;

    public ServiceBillService(
        JdbcTemplate jdbcTemplate,
        PostgresWalletRepositoryAdapter walletRepository
    ){
        this.jdbcTemplate = jdbcTemplate;
        this.walletRepository = walletRepository;
    }

    public List<ServiceBill> getBillsByPhone(String phoneNumber){
        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new IllegalArgumentException("El numero de celular es obligatorio.");
        }
        String sql = """
                    SELECT id, wallet_phone, company_name, service_category,
                           supply_number, amount, due_date, paid, paid_at
                    FROM service_bills
                    WHERE wallet_phone = ?
                    ORDER BY paid ASC, due_date ASC
                    """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> mapBill(rs), phoneNumber.trim());
    }

    public List<ServiceBill> findPendingByCompanyAndCode(String companyName, String serviceCategory, String supplyOrDni) {
        if (companyName == null || companyName.isBlank() || supplyOrDni == null || supplyOrDni.isBlank()) {
            throw new IllegalArgumentException("Empresa y DNI/código son obligatorios");
        }
        String sql = """
                SELECT id, wallet_phone, company_name, service_category,
                       supply_number, amount, due_date, paid, paid_at
                FROM service_bills
                WHERE LOWER(company_name) = LOWER(?)
                  AND LOWER(service_category) = LOWER(?)
                  AND supply_number = ?
                  AND paid = false
                ORDER BY due_date ASC
                """;
        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapBill(rs),
                companyName.trim(),
                serviceCategory.trim(),
                supplyOrDni.trim()
        );
    }

    @Transactional
    public ServiceBill payBill(String phoneNumber, UUID billId){
        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new IllegalArgumentException("El numero de celular es obligatorio.");
        }
        String cleanPhone = phoneNumber.trim();

        ServiceBill bill = findById(billId);
        if (bill == null) {
            throw new IllegalArgumentException("No se encontro el recibo solicitado");
        }

        ServiceBill paidBill = bill.markAsPaid(Instant.now());
        Wallet wallet = walletRepository.findByPhoneNumber(cleanPhone);
        if (wallet == null){
            throw new IllegalArgumentException("No existe una billetera asociada al numero: " +cleanPhone);
        }
        Wallet updatedWallet = wallet.debit(bill.amount());

        jdbcTemplate.update(
                "UPDATE wallets SET balance = ? WHERE id = ?",
                updatedWallet.balance(),
                updatedWallet.id()
        );
        jdbcTemplate.update(
                "UPDATE service_bills SET paid = true, paid_at = ?, wallet_phone = ? WHERE id = ?",
                Timestamp.from(paidBill.paidAt()),
                cleanPhone,
                paidBill.id()
        );

        return new ServiceBill(
                paidBill.id(),
                cleanPhone,
                paidBill.companyName(),
                paidBill.serviceCategory(),
                paidBill.supplyNumber(),
                paidBill.amount(),
                paidBill.dueDate(),
                true,
                paidBill.paidAt()
        );
    }

    private ServiceBill findById(UUID billId) {
        String sql = """
                    SELECT id, wallet_phone, company_name, service_category,
                           supply_number, amount, due_date, paid, paid_at
                    FROM service_bills
                    WHERE id = ?
                    """;
        List<ServiceBill> results = jdbcTemplate.query(sql, (rs, rowNum) -> mapBill(rs), billId);
        return results.isEmpty() ? null : results.get(0);
    }

    private ServiceBill mapBill(ResultSet rs) throws SQLException{
        Timestamp paidAtTs = rs.getTimestamp("paid_at");
        return new ServiceBill(
                UUID.fromString(rs.getString("id")),
                rs.getString("wallet_phone"),
                rs.getString("company_name"),
                rs.getString("service_category"),
                rs.getString("supply_number"),
                rs.getBigDecimal("amount"),
                rs.getDate("due_date").toLocalDate(),
                rs.getBoolean("paid"),
                paidAtTs == null ? null : paidAtTs.toInstant()
        );
    }
}
