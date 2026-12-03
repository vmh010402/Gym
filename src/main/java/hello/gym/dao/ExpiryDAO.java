package hello.gym.dao;

import hello.gym.model.Member;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ExpiryDAO {
    public List<Member> findMembers() throws SQLException {
        String sql = "SELECT m.id, m.member_code, m.name, m.phone, m.email, m.package_id, "
                + "COALESCE(p.name, 'Chưa đăng ký') AS package_name, m.start_date, m.end_date "
                + "FROM members m LEFT JOIN packages p ON m.package_id = p.id ORDER BY m.end_date ASC";
        List<Member> members = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                int packageId = result.getInt("package_id");
                Integer nullablePackageId = result.wasNull() ? null : packageId;
                Member member = new Member(result.getInt("id"), result.getString("member_code"),
                        result.getString("name"), result.getString("phone"), result.getString("email"),
                        nullablePackageId, result.getDate("start_date").toLocalDate(),
                        result.getDate("end_date").toLocalDate());
                member.setPackageName(result.getString("package_name"));
                members.add(member);
            }
        }
        return members;
    }

    public int renew(int memberId, int packageId, java.time.LocalDate startDate,
            java.time.LocalDate endDate) throws SQLException {
        String sql = "UPDATE members SET package_id = ?, start_date = ?, end_date = ? WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, packageId);
            statement.setDate(2, java.sql.Date.valueOf(startDate));
            statement.setDate(3, java.sql.Date.valueOf(endDate));
            statement.setInt(4, memberId);
            return statement.executeUpdate();
        }
    }
}
