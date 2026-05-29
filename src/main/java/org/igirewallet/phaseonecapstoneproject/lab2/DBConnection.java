package org.igirewallet.phaseonecapstoneproject.lab2;

import java.sql.*;

public class DBConnection {

    private static final String URL = "jdbc:postgresql://localhost:5432/igirewallet";
    private static final String USER = "postgres";
    private static final String PASSWORD = "@Chadia0799321180";
    private static final String DEFAULT_ADMIN_PHONE = "0799321180";

    public static final String TYPE_WALLET = "WALLET";
    public static final String TYPE_SAVINGS = "SAVINGS";

    private static Connection conn;

    public static Connection getConnection() {
        try {
            if (conn == null || conn.isClosed()) {
                Class.forName("org.postgresql.Driver");
                conn = DriverManager.getConnection(URL, USER, PASSWORD);
                migrateLegacySchemaIfNeeded(conn);
                createTables(conn);
                migrateColumns(conn);
                promoteDefaultAdmin(conn);
            }
        } catch (Exception e) {
            throw new RuntimeException("Database connection failed: " + e.getMessage(), e);
        }
        return conn;
    }

    private static void migrateLegacySchemaIfNeeded(Connection connection) {
        try {
            DatabaseMetaData meta = connection.getMetaData();
            try (ResultSet cols = meta.getColumns(null, "public", "accounts", "phone_number")) {
                if (!cols.next()) {
                    try (Statement st = connection.createStatement()) {
                        st.execute("DROP TABLE IF EXISTS transactions CASCADE");
                        st.execute("DROP TABLE IF EXISTS processed_requests CASCADE");
                        st.execute("DROP TABLE IF EXISTS accounts CASCADE");
                        st.execute("DROP TABLE IF EXISTS customers CASCADE");
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Schema migration failed: " + e.getMessage(), e);
        }
    }

    private static void createTables(Connection connection) {
        String[] ddl = {
                """
                CREATE TABLE IF NOT EXISTS customers (
                    id SERIAL PRIMARY KEY,
                    full_name VARCHAR(100) NOT NULL,
                    email VARCHAR(100),
                    phone_number VARCHAR(20) UNIQUE NOT NULL,
                    role VARCHAR(20) DEFAULT 'USER',
                    account_status VARCHAR(20) DEFAULT 'ACTIVE',
                    failed_attempts INT DEFAULT 0,
                    locked_until TIMESTAMP,
                    last_active_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    inactive_since TIMESTAMP
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS accounts (
                    id SERIAL PRIMARY KEY,
                    phone_number VARCHAR(20) NOT NULL,
                    account_type VARCHAR(20) NOT NULL,
                    balance DOUBLE PRECISION DEFAULT 0,
                    pin VARCHAR(5) NOT NULL,
                    lock_start TIMESTAMP,
                    loan_balance DOUBLE PRECISION DEFAULT 0,
                    loan_due_date TIMESTAMP,
                    UNIQUE (phone_number, account_type)
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS transactions (
                    id SERIAL PRIMARY KEY,
                    phone_number VARCHAR(20) NOT NULL,
                    reference_id VARCHAR(100) UNIQUE NOT NULL,
                    amount DOUBLE PRECISION NOT NULL,
                    transaction_type VARCHAR(30) NOT NULL,
                    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS processed_requests (
                    id SERIAL PRIMARY KEY,
                    reference_id VARCHAR(100) UNIQUE NOT NULL,
                    processed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS notifications (
                    id SERIAL PRIMARY KEY,
                    customer_id INTEGER NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
                    message TEXT NOT NULL,
                    type VARCHAR(50) NOT NULL,
                    reference_id VARCHAR(100),
                    amount DOUBLE PRECISION DEFAULT 0,
                    is_read BOOLEAN DEFAULT false,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
                """
        };

        try (Statement st = connection.createStatement()) {
            for (String sql : ddl) {
                st.execute(sql);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create tables: " + e.getMessage(), e);
        }
    }

    private static void migrateColumns(Connection connection) {
        String[] alters = {
                "ALTER TABLE accounts ALTER COLUMN pin TYPE VARCHAR(5)",
                "ALTER TABLE accounts ADD COLUMN IF NOT EXISTS loan_balance DOUBLE PRECISION DEFAULT 0",
                "ALTER TABLE accounts ADD COLUMN IF NOT EXISTS loan_due_date TIMESTAMP",
                "ALTER TABLE customers ADD COLUMN IF NOT EXISTS role VARCHAR(20) DEFAULT 'USER'",
                "ALTER TABLE customers ADD COLUMN IF NOT EXISTS account_status VARCHAR(20) DEFAULT 'ACTIVE'",
                "ALTER TABLE customers ADD COLUMN IF NOT EXISTS failed_attempts INT DEFAULT 0",
                "ALTER TABLE customers ADD COLUMN IF NOT EXISTS locked_until TIMESTAMP",
                "ALTER TABLE customers ADD COLUMN IF NOT EXISTS last_active_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP",
                "ALTER TABLE customers ADD COLUMN IF NOT EXISTS inactive_since TIMESTAMP"
        };
        try (Statement st = connection.createStatement()) {
            for (String sql : alters) {
                try {
                    st.execute(sql);
                } catch (SQLException ignored) {
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private static void promoteDefaultAdmin(Connection connection) {
        String sql = "UPDATE customers SET role = 'ADMIN' WHERE phone_number = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, DEFAULT_ADMIN_PHONE);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to promote default admin: " + e.getMessage(), e);
        }
    }
}
