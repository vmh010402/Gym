package hello.gym.dao;

import hello.gym.model.CheckinLog;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class CheckinDAO {
    public List<CheckinLog> findAll(boolean todayOnly) throws SQLException {
        String sql = "SELECT c.log_id AS id, c.member_id, m.member_code, m.full_name AS name, "
                + "COALESCE(p.package_name, 'Không có') AS package_name, c.checkin_time, "
                + "CASE c.result WHEN 'SUCCESS' THEN 'Hợp lệ' "
                + "WHEN 'EXPIRED' THEN 'Từ chối (Hết hạn)' "
                + "WHEN 'LOCKED' THEN 'Từ chối (Đã khóa)' "
                + "ELSE 'Từ chối (Chưa có gói)' END AS display_result, c.note "
                + "FROM checkin_logs c JOIN members m ON c.member_id = m.member_id "
                + "LEFT JOIN subscriptions s ON s.sub_id = ("
                + "SELECT s2.sub_id FROM subscriptions s2 WHERE s2.member_id = m.member_id "
                + "ORDER BY (s2.status = 'ACTIVE') DESC, s2.sub_id DESC LIMIT 1) "
                + "LEFT JOIN packages p ON s.package_id = p.package_id "
                + (todayOnly ? "WHERE DATE(c.checkin_time) = CURDATE() " : "")
                + "ORDER BY c.checkin_time DESC, c.log_id DESC";
        List<CheckinLog> logs = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                Timestamp timestamp = result.getTimestamp("checkin_time");
                CheckinLog log = new CheckinLog(result.getInt("id"), result.getInt("member_id"),
                        timestamp == null ? null : timestamp.toLocalDateTime(),
                        result.getString("display_result"), result.getString("note"));
                log.setMemberCode(result.getString("member_code"));
                log.setMemberName(result.getString("name"));
                log.setPackageName(result.getString("package_name"));
                logs.add(log);
            }
        }
        return logs;
    }

    public void insert(int memberId, String result, String note) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO checkin_logs (member_id, result, note) VALUES (?, ?, ?)")) {
            statement.setInt(1, memberId);
            statement.setString(2, result);
            statement.setString(3, note);
            statement.executeUpdate();
        }
    }
}
