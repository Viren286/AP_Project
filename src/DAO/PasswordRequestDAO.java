package DAO;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PasswordRequestDAO {

    // Create a new request
    public boolean createRequest(int uid, String newHash) {
        String sql = "INSERT INTO password_requests (uid, new_password_hash) VALUES (?, ?)";
        try (Connection conn = DatabaseConnection.getAuthConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, uid);
            stmt.setString(2, newHash);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    // Get all pending requests
    public List<RequestData> getAllRequests() {
        List<RequestData> list = new ArrayList<>();
        String sql = "SELECT r.req_id, r.uid, u.username, r.new_password_hash, r.request_date " +
                "FROM password_requests r JOIN users u ON r.uid = u.uid";

        try (Connection conn = DatabaseConnection.getAuthConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            ResultSet rs = stmt.executeQuery();
            while(rs.next()) {
                list.add(new RequestData(
                        rs.getInt("req_id"),
                        rs.getInt("uid"),
                        rs.getString("username"),
                        rs.getString("new_password_hash"),
                        rs.getTimestamp("request_date").toString()
                ));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    // Delete request (after approval or rejection)
    public boolean deleteRequest(int reqId) {
        String sql = "DELETE FROM password_requests WHERE req_id = ?";
        try (Connection conn = DatabaseConnection.getAuthConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, reqId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    // Helper Data Class
    public static class RequestData {
        public int reqId;
        public int uid;
        public String username;
        public String newHash;
        public String date;

        public RequestData(int r, int u, String n, String h, String d) {
            this.reqId=r; this.uid=u; this.username=n; this.newHash=h; this.date=d;
        }
    }
}