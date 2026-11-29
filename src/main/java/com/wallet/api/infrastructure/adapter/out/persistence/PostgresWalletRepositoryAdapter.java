package com.wallet.api.infrastructure.adapter.out.persistence;

import com.wallet.api.application.port.out.WalletRepositoryPort;
import com.wallet.api.domain.model.Wallet;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

@Repository
public class PostgresWalletRepositoryAdapter implements WalletRepositoryPort {
    private final JdbcTemplate jdbcTemplate;

    public PostgresWalletRepositoryAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Wallet findByPhoneNumber(String phoneNumber) {
        String sql = "SELECT id, phone_number, owner_name, balance, created_at FROM wallets WHERE phone_number = ?";
        List<Wallet> results = jdbcTemplate.query(sql, (rs, rowNum) -> mapWallet(rs), phoneNumber);
        return results.isEmpty() ? null : results.get(0);
    }

    @Override
    @Transactional
    public void updateBalances(Wallet senderWallet, Wallet receiverWallet) {
        Wallet first = senderWallet.id().compareTo(receiverWallet.id()) < 0 ? senderWallet : receiverWallet;
        Wallet second = (first == senderWallet) ? receiverWallet : senderWallet;

        String sql = "UPDATE wallets SET balance = ? WHERE id = ?";
        jdbcTemplate.update(sql, first.balance(), first.id());
        jdbcTemplate.update(sql, second.balance(), second.id());
    }

    @Override
    public List<Wallet> findAll() {
        String sql = "SELECT id, phone_number, owner_name, balance, created_at FROM wallets ORDER BY owner_name ASC";
        return jdbcTemplate.query(sql, (rs, rowNum) -> mapWallet(rs));
    }

    private Wallet mapWallet(ResultSet rs) throws SQLException {
        return new Wallet(
                UUID.fromString(rs.getString("id")),
                rs.getString("phone_number"),
                rs.getString("owner_name"),
                rs.getBigDecimal("balance"),
                rs.getTimestamp("created_at").toInstant()
        );
    }
}
