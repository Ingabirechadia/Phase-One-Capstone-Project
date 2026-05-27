package org.igirewallet.phaseonecapstoneproject.lab2;



import org.igirewallet.phaseonecapstoneproject.lab1.Account;
import org.igirewallet.phaseonecapstoneproject.lab1.SavingsAccount;
import org.igirewallet.phaseonecapstoneproject.lab1.WalletAccount;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AccountDAO {

    public boolean walletExists(String phoneNumber) {
        return accountExists(phoneNumber, DBConnection.TYPE_WALLET);
    }

    public boolean accountExists(String phoneNumber, String accountType) {
        String sql = "SELECT 1 FROM accounts WHERE phone_number = ? AND account_type = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phoneNumber);
            ps.setString(2, accountType);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public boolean validatePin(String phoneNumber, String pin, String accountType) {
        if (!Account.isValidPinFormat(pin)) {
            return false;
        }
        String sql = "SELECT pin FROM accounts WHERE phone_number = ? AND account_type = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phoneNumber);
            ps.setString(2, accountType);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return pin.equals(rs.getString("pin"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return false;
    }

    public int create(String phoneNumber, String accountType, String pin, double balance) {
        if (!Account.isValidPinFormat(pin)) {
            throw new IllegalArgumentException("PIN must be exactly " + Account.PIN_LENGTH + " digits");
        }
        String sql = """
                INSERT INTO accounts (phone_number, account_type, balance, pin)
                VALUES (?, ?, ?, ?) RETURNING id
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phoneNumber);
            ps.setString(2, accountType);
            ps.setDouble(3, balance);
            ps.setString(4, pin);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not create account: " + e.getMessage(), e);
        }
        return -1;
    }

    public void insertAccount(String phoneNumber, String accountType, String pin, double balance) {
        create(phoneNumber, accountType, pin, balance);
    }

    public Optional<Account> findById(int id) {
        String sql = "SELECT phone_number, account_type FROM accounts WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String phone = rs.getString("phone_number");
                    String type = rs.getString("account_type");
                    if (DBConnection.TYPE_WALLET.equals(type)) {
                        return Optional.ofNullable(loadWallet(phone));
                    }
                    return Optional.ofNullable(loadSavings(phone));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return Optional.empty();
    }

    public List<Account> findByCustomerId(int customerId) {
        List<Account> accounts = new ArrayList<>();
        String sql = """
                SELECT a.phone_number FROM accounts a
                JOIN customers c ON c.phone_number = a.phone_number
                WHERE c.id = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String phone = rs.getString("phone_number");
                    WalletAccount w = loadWallet(phone);
                    SavingsAccount s = loadSavings(phone);
                    if (w != null) {
                        accounts.add(w);
                    }
                    if (s != null) {
                        accounts.add(s);
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return accounts;
    }

    public void updateBalance(Account account, String accountType) {
        updateBalance(account.getPhoneNumber(), accountType, account.getBalance());
    }

    public void updateBalance(String phoneNumber, String accountType, double balance) {
        try (Connection conn = DBConnection.getConnection()) {
            updateBalance(phoneNumber, accountType, balance, conn);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void updateBalance(String phoneNumber, String accountType, double balance, Connection conn) throws SQLException {
        String sql = "UPDATE accounts SET balance = ? WHERE phone_number = ? AND account_type = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, balance);
            ps.setString(2, phoneNumber);
            ps.setString(3, accountType);
            ps.executeUpdate();
        }
    }


    public void updateLoan(SavingsAccount savings) {
        try (Connection conn = DBConnection.getConnection()) {
            updateLoan(savings, conn);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void updateLoan(SavingsAccount savings, Connection conn) throws SQLException {
        String sql = """
                UPDATE accounts SET loan_balance = ?, loan_due_date = ?
                WHERE phone_number = ? AND account_type = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, savings.getLoanBalance());
            if (savings.getLoanDueDate() != null) {
                ps.setTimestamp(2, Timestamp.valueOf(savings.getLoanDueDate()));
            } else {
                ps.setNull(2, Types.TIMESTAMP);
            }
            ps.setString(3, savings.getPhoneNumber());
            ps.setString(4, DBConnection.TYPE_SAVINGS);
            ps.executeUpdate();
        }
    }

    public void updatePin(String phoneNumber, String accountType, String pin) {
        if (!Account.isValidPinFormat(pin)) {
            throw new IllegalArgumentException("PIN must be exactly " + Account.PIN_LENGTH + " digits");
        }
        String sql = "UPDATE accounts SET pin = ? WHERE phone_number = ? AND account_type = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pin);
            ps.setString(2, phoneNumber);
            ps.setString(3, accountType);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void updateSavingsLock(String phoneNumber, LocalDateTime lockStart) {
        try (Connection conn = DBConnection.getConnection()) {
            updateSavingsLock(phoneNumber, lockStart, conn);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void updateSavingsLock(String phoneNumber, LocalDateTime lockStart, Connection conn) throws SQLException {
        String sql = "UPDATE accounts SET lock_start = ? WHERE phone_number = ? AND account_type = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (lockStart != null) {
                ps.setTimestamp(1, Timestamp.valueOf(lockStart));
            } else {
                ps.setNull(1, Types.TIMESTAMP);
            }
            ps.setString(2, phoneNumber);
            ps.setString(3, DBConnection.TYPE_SAVINGS);
            ps.executeUpdate();
        }
    }

    public void delete(int accountId) {
        String sql = "DELETE FROM accounts WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public WalletAccount loadWallet(String phoneNumber) {
        return (WalletAccount) loadAccount(phoneNumber, DBConnection.TYPE_WALLET);
    }

    public SavingsAccount loadSavings(String phoneNumber) {
        return (SavingsAccount) loadAccount(phoneNumber, DBConnection.TYPE_SAVINGS);
    }

    private Account loadAccount(String phoneNumber, String accountType) {
        String sql = """
                SELECT id, balance, pin, lock_start, loan_balance, loan_due_date
                FROM accounts WHERE phone_number = ? AND account_type = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phoneNumber);
            ps.setString(2, accountType);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                int id = rs.getInt("id");
                double balance = rs.getDouble("balance");
                String pin = rs.getString("pin");
                Timestamp lockTs = rs.getTimestamp("lock_start");

                if (DBConnection.TYPE_WALLET.equals(accountType)) {
                    return new WalletAccount(id, phoneNumber, balance, pin);
                }
                SavingsAccount savings = new SavingsAccount(id, phoneNumber, balance, pin);
                if (lockTs != null) {
                    savings.setLockStartDate(lockTs.toLocalDateTime());
                    savings.setLockedDepositActive(true);
                }
                savings.setLoanBalance(rs.getDouble("loan_balance"));
                Timestamp due = rs.getTimestamp("loan_due_date");
                if (due != null) {
                    savings.setLoanDueDate(due.toLocalDateTime());
                }
                return savings;
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public List<WalletAccount> loadAllWallets() {
        List<WalletAccount> list = new ArrayList<>();
        String sql = "SELECT phone_number FROM accounts WHERE account_type = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, DBConnection.TYPE_WALLET);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    WalletAccount wallet = loadWallet(rs.getString("phone_number"));
                    if (wallet != null) {
                        list.add(wallet);
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
    }
}
