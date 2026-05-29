package org.igirewallet.phaseonecapstoneproject.lab2;

import org.igirewallet.phaseonecapstoneproject.lab1.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CustomerDAO {

    public record InactivityCleanupResult(int markedInactive, int deletedAccounts) {}

    public boolean exists(String phoneNumber) {
        String sql = "SELECT 1 FROM customers WHERE phone_number = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phoneNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public int create(Customer customer) {
        String sql = """
                INSERT INTO customers (full_name, email, phone_number, role, account_status, failed_attempts, locked_until, last_active_at, inactive_since)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, customer.getFullName());
            ps.setString(2, customer.getEmail());
            ps.setString(3, customer.getPhoneNumber());
            ps.setString(4, customer.getRole());
            ps.setString(5, customer.getAccountStatus());
            ps.setInt(6, customer.getFailedAttempts());
            ps.setTimestamp(7, customer.getLockedUntil() != null ? java.sql.Timestamp.valueOf(customer.getLockedUntil()) : null);
            ps.setTimestamp(8, customer.getLastActiveAt() != null ? java.sql.Timestamp.valueOf(customer.getLastActiveAt()) : java.sql.Timestamp.valueOf(java.time.LocalDateTime.now()));
            ps.setTimestamp(9, customer.getInactiveSince() != null ? java.sql.Timestamp.valueOf(customer.getInactiveSince()) : null);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    customer.setId(id);
                    return id;
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not save customer: " + e.getMessage(), e);
        }
        return -1;
    }

    public void save(Customer customer) {
        create(customer);
    }

    public Optional<Customer> findById(int id) {
        String sql = "SELECT id, full_name, email, phone_number, role, account_status, failed_attempts, locked_until, last_active_at, inactive_since FROM customers WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    public Optional<Customer> findByPhone(String phone) {
        String sql = "SELECT id, full_name, email, phone_number, role, account_status, failed_attempts, locked_until, last_active_at, inactive_since FROM customers WHERE phone_number = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phone);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    public Optional<Customer> findByEmail(String email) {
        String sql = "SELECT id, full_name, email, phone_number, role, account_status, failed_attempts, locked_until, last_active_at, inactive_since FROM customers WHERE email = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    public List<Customer> findAll() {
        List<Customer> list = new ArrayList<>();
        String sql = "SELECT id, full_name, email, phone_number, role, account_status, failed_attempts, locked_until, last_active_at, inactive_since FROM customers ORDER BY full_name";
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

    public void update(Customer customer) {
        String sql = """
                UPDATE customers
                SET full_name = ?, email = ?, phone_number = ?, role = ?, account_status = ?, failed_attempts = ?, locked_until = ?, last_active_at = ?, inactive_since = ?
                WHERE id = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, customer.getFullName());
            ps.setString(2, customer.getEmail());
            ps.setString(3, customer.getPhoneNumber());
            ps.setString(4, customer.getRole());
            ps.setString(5, customer.getAccountStatus());
            ps.setInt(6, customer.getFailedAttempts());
            ps.setTimestamp(7, customer.getLockedUntil() != null ? java.sql.Timestamp.valueOf(customer.getLockedUntil()) : null);
            ps.setTimestamp(8, customer.getLastActiveAt() != null ? java.sql.Timestamp.valueOf(customer.getLastActiveAt()) : null);
            ps.setTimestamp(9, customer.getInactiveSince() != null ? java.sql.Timestamp.valueOf(customer.getInactiveSince()) : null);
            ps.setInt(10, customer.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void incrementFailedAttempts(String phone) {
        String sql = "UPDATE customers SET failed_attempts = failed_attempts + 1 WHERE phone_number = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phone);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void lockAccount(String phone, java.time.LocalDateTime lockedUntil) {
        String sql = "UPDATE customers SET locked_until = ? WHERE phone_number = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, java.sql.Timestamp.valueOf(lockedUntil));
            ps.setString(2, phone);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void resetFailedAttempts(String phone) {
        String sql = "UPDATE customers SET failed_attempts = 0, locked_until = NULL WHERE phone_number = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phone);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void touchLastActive(String phone) {
        try (Connection conn = DBConnection.getConnection()) {
            touchLastActive(phone, conn);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void touchLastActive(String phone, Connection conn) throws SQLException {
        String sql = """
                UPDATE customers
                SET last_active_at = CURRENT_TIMESTAMP,
                    account_status = CASE WHEN account_status = 'INACTIVE' THEN account_status ELSE account_status END
                WHERE phone_number = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phone);
            ps.executeUpdate();
        }
    }

    public void markInactive(String phone) {
        String sql = """
                UPDATE customers
                SET account_status = 'INACTIVE',
                    inactive_since = COALESCE(inactive_since, CURRENT_TIMESTAMP)
                WHERE phone_number = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phone);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public InactivityCleanupResult cleanupInactiveAccounts() {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int deleted = deleteStaleActiveAccounts(conn);
                conn.commit();
                return new InactivityCleanupResult(0, deleted);
            } catch (SQLException e) {
                conn.rollback();
                throw new RuntimeException("Failed to delete stale accounts: " + e.getMessage(), e);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete stale accounts: " + e.getMessage(), e);
        }
    }

    public int deleteStaleActiveAccounts(Connection conn) throws SQLException {
        List<String> phones = new ArrayList<>();
        String selectSql = """
                SELECT phone_number
                FROM customers
                WHERE account_status = 'ACTIVE'
                  AND last_active_at IS NOT NULL
                  AND last_active_at < CURRENT_TIMESTAMP - INTERVAL '60 days'
                """;
        try (PreparedStatement ps = conn.prepareStatement(selectSql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                phones.add(rs.getString("phone_number"));
            }
        }

        int deleted = 0;
        for (String phone : phones) {
            deleteCustomerData(phone, conn);
            deleted++;
        }
        return deleted;
    }

    public int deleteExpiredInactiveAccounts(Connection conn) throws SQLException {
        List<String> phones = new ArrayList<>();
        String selectSql = """
                SELECT phone_number
                FROM customers
                WHERE account_status = 'INACTIVE'
                  AND inactive_since IS NOT NULL
                  AND inactive_since < CURRENT_TIMESTAMP - INTERVAL '30 days'
                """;
        try (PreparedStatement ps = conn.prepareStatement(selectSql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                phones.add(rs.getString("phone_number"));
            }
        }

        int deleted = 0;
        for (String phone : phones) {
            deleteCustomerData(phone, conn);
            deleted++;
        }
        return deleted;
    }

    public void deleteCustomerData(String phone, Connection conn) throws SQLException {
        try (PreparedStatement processed = conn.prepareStatement("""
                DELETE FROM processed_requests
                WHERE reference_id IN (
                    SELECT reference_id FROM transactions WHERE phone_number = ?
                )
                """)) {
            processed.setString(1, phone);
            processed.executeUpdate();
        }

        try (PreparedStatement tx = conn.prepareStatement("DELETE FROM transactions WHERE phone_number = ?")) {
            tx.setString(1, phone);
            tx.executeUpdate();
        }

        try (PreparedStatement accounts = conn.prepareStatement("DELETE FROM accounts WHERE phone_number = ?")) {
            accounts.setString(1, phone);
            accounts.executeUpdate();
        }

        try (PreparedStatement customer = conn.prepareStatement("DELETE FROM customers WHERE phone_number = ?")) {
            customer.setString(1, phone);
            customer.executeUpdate();
        }
    }

    public void delete(int id) {
        String sql = "DELETE FROM customers WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private Customer map(ResultSet rs) throws SQLException {
        Customer c = new Customer(
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("phone_number"));
        c.setId(rs.getInt("id"));
        c.setRole(rs.getString("role"));
        c.setAccountStatus(rs.getString("account_status"));
        c.setFailedAttempts(rs.getInt("failed_attempts"));
        java.sql.Timestamp locked = rs.getTimestamp("locked_until");
        if (locked != null) {
            c.setLockedUntil(locked.toLocalDateTime());
        }
        java.sql.Timestamp lastActive = rs.getTimestamp("last_active_at");
        if (lastActive != null) {
            c.setLastActiveAt(lastActive.toLocalDateTime());
        }
        java.sql.Timestamp inactiveSince = rs.getTimestamp("inactive_since");
        if (inactiveSince != null) {
            c.setInactiveSince(inactiveSince.toLocalDateTime());
        }
        return c;
    }
}
