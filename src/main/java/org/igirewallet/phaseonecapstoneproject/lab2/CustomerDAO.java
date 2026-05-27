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
                INSERT INTO customers (full_name, email, phone_number, role, failed_attempts, locked_until) VALUES (?, ?, ?, ?, ?, ?) RETURNING id
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, customer.getFullName());
            ps.setString(2, customer.getEmail());
            ps.setString(3, customer.getPhoneNumber());
            ps.setString(4, customer.getRole());
            ps.setInt(5, customer.getFailedAttempts());
            ps.setTimestamp(6, customer.getLockedUntil() != null ? java.sql.Timestamp.valueOf(customer.getLockedUntil()) : null);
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
        String sql = "SELECT id, full_name, email, phone_number, role, failed_attempts, locked_until FROM customers WHERE id = ?";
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
        String sql = "SELECT id, full_name, email, phone_number, role, failed_attempts, locked_until FROM customers WHERE phone_number = ?";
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
        String sql = "SELECT id, full_name, email, phone_number, role, failed_attempts, locked_until FROM customers WHERE email = ?";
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
        String sql = "SELECT id, full_name, email, phone_number, role, failed_attempts, locked_until FROM customers ORDER BY full_name";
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
        String sql = "UPDATE customers SET full_name = ?, email = ?, phone_number = ?, role = ?, failed_attempts = ?, locked_until = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, customer.getFullName());
            ps.setString(2, customer.getEmail());
            ps.setString(3, customer.getPhoneNumber());
            ps.setString(4, customer.getRole());
            ps.setInt(5, customer.getFailedAttempts());
            ps.setTimestamp(6, customer.getLockedUntil() != null ? java.sql.Timestamp.valueOf(customer.getLockedUntil()) : null);
            ps.setInt(7, customer.getId());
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
        c.setFailedAttempts(rs.getInt("failed_attempts"));
        java.sql.Timestamp locked = rs.getTimestamp("locked_until");
        if (locked != null) {
            c.setLockedUntil(locked.toLocalDateTime());
        }
        return c;
    }
}
