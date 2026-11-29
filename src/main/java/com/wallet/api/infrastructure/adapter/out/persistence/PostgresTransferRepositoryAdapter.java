package com.wallet.api.infrastructure.adapter.out.persistence;

import com.wallet.api.application.port.out.TransferRepositoryPort;
import com.wallet.api.domain.model.DestinationPlatform;
import com.wallet.api.domain.model.Transfer;
import com.wallet.api.domain.model.TransferStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;

@Repository
public class PostgresTransferRepositoryAdapter implements TransferRepositoryPort {
    private final JdbcTemplate jdbcTemplate;

    public PostgresTransferRepositoryAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Transfer findByIdempotencyKey(String idempotencyKey) {
        String sql = """
                    SELECT id, idempotency_key, sender_wallet_id, receiver_wallet_id,
                           amount, description, destination_platform, operation_number,
                           security_code, status, created_at
                    FROM transfers
                    WHERE idempotency_key = ?
                    """;
        List<Transfer> results = jdbcTemplate.query(sql, (rs, rowNum) -> mapTransfer(rs), idempotencyKey);
        return results.isEmpty() ? null : results.get(0);
    }

    @Override
    public void save(Transfer transfer) {
        String sql = """
                    INSERT INTO transfers (
                        id, idempotency_key, sender_wallet_id, receiver_wallet_id,
                        amount, description, destination_platform, operation_number,
                        security_code, status, created_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """;
        jdbcTemplate.update(
                sql,
                transfer.id(),
                transfer.idempotencyKey(),
                transfer.senderWalletId(),
                transfer.receiverWalletId(),
                transfer.amount(),
                transfer.description(),
                transfer.destinationPlatform().name(),
                transfer.operationNumber(),
                transfer.securityCode(),
                transfer.status().name(),
                Timestamp.from(transfer.createdAt())
        );
    }

    @Override
    public List<Transfer> findRecentByWalletId(UUID walletId) {
        String sql = """
                    SELECT id, idempotency_key, sender_wallet_id, receiver_wallet_id,
                           amount, description, destination_platform, operation_number,
                           security_code, status, created_at
                    FROM transfers
                    WHERE sender_wallet_id = ? OR receiver_wallet_id = ?
                    ORDER BY created_at DESC
                    """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> mapTransfer(rs), walletId, walletId);
    }

    private Transfer mapTransfer(ResultSet rs) throws SQLException {
        return new Transfer(
                UUID.fromString(rs.getString("id")),
                rs.getString("idempotency_key"),
                UUID.fromString(rs.getString("sender_wallet_id")),
                UUID.fromString(rs.getString("receiver_wallet_id")),
                rs.getBigDecimal("amount"),
                rs.getString("description"),
                DestinationPlatform.valueOf(rs.getString("destination_platform")),
                rs.getString("operation_number"),
                rs.getString("security_code"),
                TransferStatus.valueOf(rs.getString("status")),
                rs.getTimestamp("created_at").toInstant()
        );
    }
}
