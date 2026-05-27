package org.igirewallet.phaseonecapstoneproject.lab2;

import org.igirewallet.phaseonecapstoneproject.lab1.Transaction;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TransactionDAO {

    public record AdminTransaction(
            int id,
            String customerName,
            String phoneNumber,
            String referenceId,
            double amount,
            String transactionType,
            java.time.LocalDateTime timestamp
    ) {
    }

    public void save(Transaction transaction, String phoneNumber) {
        create(transaction, phoneNumber);
    }

    public void create(Transaction transaction, String phoneNumber) {
        try (Connection conn = DBConnection.getConnection()) {
            create(transaction, phoneNumber, conn);
        } catch (SQLException e) {
            throw new RuntimeException("Could not save transaction: " + e.getMessage(), e);
        }
    }

    public void create(Transaction transaction, String phoneNumber, Connection conn) throws SQLException {
        String sql = """
                INSERT INTO transactions (phone_number, reference_id, amount, transaction_type, timestamp)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phoneNumber);
            ps.setString(2, transaction.getReferenceId());
            ps.setDouble(3, transaction.getAmount());
            ps.setString(4, transaction.getTransactionType());
            ps.setTimestamp(5, Timestamp.valueOf(transaction.getTimestamp()));
            ps.executeUpdate();
        }
    }

    public List<Transaction> findByPhone(String phoneNumber) {
        return findByAccountId(phoneNumber);
    }

    public List<Transaction> findAll() {
        List<Transaction> list = new ArrayList<>();
        String sql = """
                SELECT id, reference_id, amount, transaction_type, timestamp
                FROM transactions
                ORDER BY timestamp DESC
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
    }

    public List<AdminTransaction> findAllForAdmin() {
        List<AdminTransaction> list = new ArrayList<>();
        String sql = """
                SELECT t.id, COALESCE(c.full_name, 'Unknown') AS customer_name,
                       t.phone_number, t.reference_id, t.amount, t.transaction_type, t.timestamp
                FROM transactions t
                LEFT JOIN customers c ON c.phone_number = t.phone_number
                ORDER BY t.timestamp DESC
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Timestamp ts = rs.getTimestamp("timestamp");
                list.add(new AdminTransaction(
                        rs.getInt("id"),
                        rs.getString("customer_name"),
                        rs.getString("phone_number"),
                        rs.getString("reference_id"),
                        rs.getDouble("amount"),
                        rs.getString("transaction_type"),
                        ts != null ? ts.toLocalDateTime() : null
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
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

    public boolean hasRecentDuplicateTransfer(String fromPhone, String toPhone, double amount, int delayMinutes) {
        String sql = """
                SELECT 1
                FROM transactions sender
                JOIN transactions receiver
                  ON receiver.reference_id = sender.reference_id || '_IN'
                 AND receiver.phone_number = ?
                 AND receiver.transaction_type = 'TRANSFER_RECEIVED'
                WHERE sender.phone_number = ?
                  AND sender.transaction_type = 'TRANSFER_SENT'
                  AND sender.amount = ?
                  AND sender.timestamp >= CURRENT_TIMESTAMP - (? * INTERVAL '1 minute')
                LIMIT 1
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, toPhone);
            ps.setString(2, fromPhone);
            ps.setDouble(3, amount);
            ps.setInt(4, delayMinutes);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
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
