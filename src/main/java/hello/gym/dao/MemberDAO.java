package hello.gym.dao;

import hello.gym.model.Member;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MemberDAO {
    public int nextId() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT COALESCE(MAX(id), 0) + 1 AS next_id FROM members");
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt("next_id");
        }
    }

    public List<Member> findAll(String keyword) throws SQLException {
        boolean hasKeyword = keyword != null && !keyword.isEmpty();
        String sql = "SELECT m.id, m.member_code, m.name, m.phone, m.email, m.package_id, "
                + "COALESCE(p.name, 'Chưa chọn') AS package_name, m.start_date, m.end_date "
                + "FROM members m LEFT JOIN packages p ON m.package_id = p.id "
                + (hasKeyword ? "WHERE m.member_code LIKE ? OR m.name LIKE ? OR m.phone LIKE ? " : "")
                + "ORDER BY m.id DESC";
        List<Member> members = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (hasKeyword) {
                String pattern = "%" + keyword + "%";
                statement.setString(1, pattern);
                statement.setString(2, pattern);
                statement.setString(3, pattern);
            }
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Member member = map(result);
                    member.setPackageName(result.getString("package_name"));
                    members.add(member);
                }
            }
        }
        return members;
    }

    public Member findByCode(String code) throws SQLException {
        return findOne("WHERE m.member_code = ?", code, false);
    }

    public Member findByPhone(String phone) throws SQLException {
        if (phone == null || phone.trim().isEmpty()) {
            return null;
        }
        return findOne("WHERE m.phone = ? ORDER BY m.end_date DESC LIMIT 1", phone.trim(), false);
    }

    public Member findById(int id) throws SQLException {
        return findOne("WHERE m.id = ?", id, true);
    }

    public int insert(Member member) throws SQLException {
        String sql = "INSERT INTO members (member_code, name, phone, email, package_id, start_date, end_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, member);
            return statement.executeUpdate();
        }
    }

    public int update(Member member) throws SQLException {
        String sql = "UPDATE members SET member_code = ?, name = ?, phone = ?, email = ?, "
                + "package_id = ?, start_date = ?, end_date = ? WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, member);
            statement.setInt(8, member.getId());
            return statement.executeUpdate();
        }
    }

    public int delete(int id) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM members WHERE id = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate();
        }
    }

    private Member findOne(String condition, Object value, boolean integer) throws SQLException {
        String sql = "SELECT m.id, m.member_code, m.name, m.phone, m.email, m.package_id, "
                + "COALESCE(p.name, 'Chưa đăng ký') AS package_name, m.start_date, m.end_date "
                + "FROM members m LEFT JOIN packages p ON m.package_id = p.id " + condition;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (integer) statement.setInt(1, (Integer) value);
            else statement.setString(1, (String) value);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;
                Member member = map(result);
                member.setPackageName(result.getString("package_name"));
                return member;
            }
        }
    }

    private Member map(ResultSet result) throws SQLException {
        int packageId = result.getInt("package_id");
        Integer nullablePackageId = result.wasNull() ? null : packageId;
        return new Member(result.getInt("id"), result.getString("member_code"),
                result.getString("name"), result.getString("phone"), result.getString("email"),
                nullablePackageId, result.getDate("start_date").toLocalDate(),
                result.getDate("end_date").toLocalDate());
    }

    private void bind(PreparedStatement statement, Member member) throws SQLException {
        statement.setString(1, member.getMemberCode());
        statement.setString(2, member.getName());
        statement.setString(3, member.getPhone());
        statement.setString(4, member.getEmail());
        if (member.getPackageId() == null) statement.setNull(5, java.sql.Types.INTEGER);
        else statement.setInt(5, member.getPackageId());
        statement.setDate(6, java.sql.Date.valueOf(member.getStartDate()));
        statement.setDate(7, java.sql.Date.valueOf(member.getEndDate()));
    }
}
