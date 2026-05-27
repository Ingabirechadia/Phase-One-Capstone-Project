package org.igirewallet.lab2;

import org.igirewallet.lab1.Transaction;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TransactionDAO {

    public void save(Transaction transaction, String phoneNumber) {
        create(transaction, phoneNumber);
    }

    public void create(Transaction transaction, String phoneNumber) {
        String sql = """
                INSERT INTO transactions (phone_number, reference_id, amount, transaction_type, timestamp)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phoneNumber);
            ps.setString(2, transaction.getReferenceId());
            ps.setDouble(3, transaction.getAmount());
            ps.setString(4, transaction.getTransactionType());
            ps.setTimestamp(5, Timestamp.valueOf(transaction.getTimestamp()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Could not save transaction: " + e.getMessage(), e);
        }
    }

    public List<Transaction> findByPhone(String phoneNumber) {
        return findByAccountId(phoneNumber);
    }

    public List<Transaction> findByAccountId(String phoneNumber) {
        List<Transaction> list = new ArrayList<>();
        String sql = """
                SELECT id, reference_id, amount, transaction_type, timestamp
                FROM transactions WHERE phone_number = ?
                ORDER BY timestamp DESC
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phoneNumber);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
    }

    public List<Transaction> findByDateRange(String phoneNumber, LocalDate from, LocalDate to) {
        List<Transaction> list = new ArrayList<>();
        String sql = """
                SELECT id, reference_id, amount, transaction_type, timestamp
                FROM transactions WHERE phone_number = ?
                AND timestamp >= ? AND timestamp < ?
                ORDER BY timestamp DESC
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phoneNumber);
            ps.setTimestamp(2, Timestamp.valueOf(from.atStartOfDay()));
            ps.setTimestamp(3, Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
    }

    public Map<String, Double> getDailySummary(LocalDate date) {
        Map<String, Double> summary = new HashMap<>();
        String sql = """
                SELECT transaction_type, SUM(amount) AS total
                FROM transactions
                WHERE timestamp >= ? AND timestamp < ?
                GROUP BY transaction_type
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(date.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(date.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    summary.put(rs.getString("transaction_type"), rs.getDouble("total"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return summary;
    }

    private Transaction map(ResultSet rs) throws SQLException {
        Transaction t = new Transaction();
        t.setTransactionId(rs.getInt("id"));
        t.setReferenceId(rs.getString("reference_id"));
        t.setAmount(rs.getDouble("amount"));
        t.setTransactionType(rs.getString("transaction_type"));
        Timestamp ts = rs.getTimestamp("timestamp");
        if (ts != null) {
            t.setTimestamp(ts.toLocalDateTime());
        }
        return t;
    }
}
