package hello.gym.dao;

import hello.gym.model.CheckinLog;
import hello.gym.model.Member;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class CheckinDAO {
    public List<CheckinLog> findAll(boolean todayOnly) throws SQLException {
        String sql = "SELECT c.id, c.member_id, m.member_code, m.name, "
                + "COALESCE(p.name, 'Không có') AS package_name, c.checkin_time, c.status, c.note "
                + "FROM checkins c JOIN members m ON c.member_id = m.id "
                + "LEFT JOIN packages p ON m.package_id = p.id "
                + (todayOnly ? "WHERE DATE(c.checkin_time) = CURDATE() " : "")
                + "ORDER BY c.checkin_time DESC, c.id DESC";
        List<CheckinLog> logs = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                Timestamp timestamp = result.getTimestamp("checkin_time");
                CheckinLog log = new CheckinLog(result.getInt("id"), result.getInt("member_id"),
                        timestamp == null ? null : timestamp.toLocalDateTime(),
                        result.getString("status"), result.getString("note"));
                log.setMemberCode(result.getString("member_code"));
                log.setMemberName(result.getString("name"));
                log.setPackageName(result.getString("package_name"));
                logs.add(log);
            }
        }
        return logs;
    }

    public void insert(int memberId, String status, String note) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO checkins (member_id, status, note) VALUES (?, ?, ?)")) {
            statement.setInt(1, memberId);
            statement.setString(2, status);
            statement.setString(3, note);
            statement.executeUpdate();
        }
    }
}
