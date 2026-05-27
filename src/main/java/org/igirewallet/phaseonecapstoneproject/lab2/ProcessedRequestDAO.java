package org.igirewallet.phaseonecapstoneproject.lab2;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

public class ProcessedRequestDAO {

    public boolean exists(String referenceId) {
        String sql = """
                SELECT 1 FROM processed_requests WHERE reference_id = ?
                UNION
                SELECT 1 FROM transactions WHERE reference_id = ?
                """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, referenceId);
            ps.setString(2, referenceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void save(String referenceId) {
        try (Connection conn = DBConnection.getConnection()) {
            save(referenceId, conn);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void save(String referenceId, Connection conn) throws SQLException {
        String sql = "INSERT INTO processed_requests (reference_id) VALUES (?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, referenceId);
            ps.executeUpdate();
        }
    }

    public Set<String> loadAll() {
        Set<String> refs = new HashSet<>();
        String sql = "SELECT reference_id FROM processed_requests";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                refs.add(rs.getString("reference_id"));
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return refs;
    }
}
