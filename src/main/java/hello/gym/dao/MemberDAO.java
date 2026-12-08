package hello.gym.dao;

import hello.gym.model.Member;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MemberDAO {
    private static final String MEMBER_SELECT = "SELECT m.member_id AS id, m.member_code, "
            + "m.full_name AS name, m.phone, m.email, m.gender, m.status AS member_status, "
            + "s.package_id, COALESCE(p.package_name, 'Chưa đăng ký') AS package_name, "
            + "s.start_date, s.end_date "
            + "FROM members m "
            + "LEFT JOIN subscriptions s ON s.sub_id = ("
            + "SELECT s2.sub_id FROM subscriptions s2 WHERE s2.member_id = m.member_id "
            + "ORDER BY (s2.status = 'ACTIVE') DESC, s2.sub_id DESC LIMIT 1) "
            + "LEFT JOIN packages p ON s.package_id = p.package_id ";

    public int nextId() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COALESCE(MAX(member_id), 0) + 1 AS next_id FROM members");
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt("next_id");
        }
    }

    public List<Member> findAll(String keyword) throws SQLException {
        boolean hasKeyword = keyword != null && !keyword.isEmpty();
        String sql = MEMBER_SELECT
                + (hasKeyword ? "WHERE m.member_code LIKE ? OR m.full_name LIKE ? OR m.phone LIKE ? " : "")
                + "ORDER BY m.member_id DESC";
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
                    members.add(map(result));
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
        return findOne("WHERE m.phone = ? ORDER BY s.end_date DESC LIMIT 1", phone.trim(), false);
    }

    public Member findById(int id) throws SQLException {
        return findOne("WHERE m.member_id = ?", id, true);
    }

    public int insert(Member member) throws SQLException {
        return insert(member, null);
    }

    public int insert(Member member, Integer createdBy) throws SQLException {
        String sql = "INSERT INTO members (member_code, full_name, phone, email, gender) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int memberId;
                try (PreparedStatement statement = connection.prepareStatement(sql,
                        PreparedStatement.RETURN_GENERATED_KEYS)) {
                    bindMember(statement, member);
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Không lấy được mã hội viên vừa tạo.");
                        }
                        memberId = keys.getInt(1);
                    }
                }
                insertSubscription(connection, memberId, member, createdBy);
                connection.commit();
                return 1;
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        }
    }

    public int update(Member member) throws SQLException {
        return update(member, null);
    }

    public int update(Member member, Integer createdBy) throws SQLException {
        String sql = "UPDATE members SET member_code = ?, full_name = ?, phone = ?, email = ?, gender = ? "
                + "WHERE member_id = ?";
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int updated;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    bindMember(statement, member);
                    statement.setInt(6, member.getId());
                    updated = statement.executeUpdate();
                }
                if (updated > 0 && !hasMatchingActiveSubscription(connection, member)) {
                    insertSubscription(connection, member.getId(), member, createdBy);
                }
                connection.commit();
                return updated;
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        }
    }

    public int delete(int id) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM members WHERE member_id = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate();
        }
    }

    private Member findOne(String condition, Object value, boolean integer) throws SQLException {
        String sql = MEMBER_SELECT + condition;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (integer) statement.setInt(1, (Integer) value);
            else statement.setString(1, (String) value);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? map(result) : null;
            }
        }
    }

    private Member map(ResultSet result) throws SQLException {
        int packageId = result.getInt("package_id");
        Integer nullablePackageId = result.wasNull() ? null : packageId;
        java.sql.Date startDate = result.getDate("start_date");
        java.sql.Date endDate = result.getDate("end_date");
        Member member = new Member(result.getInt("id"), result.getString("member_code"),
                result.getString("name"), result.getString("phone"), result.getString("email"),
                nullablePackageId, startDate == null ? null : startDate.toLocalDate(),
                endDate == null ? null : endDate.toLocalDate());
        member.setPackageName(result.getString("package_name"));
        member.setGender(result.getString("gender"));
        member.setStatus(result.getString("member_status"));
        return member;
    }

    private void bindMember(PreparedStatement statement, Member member) throws SQLException {
        statement.setString(1, member.getMemberCode());
        statement.setString(2, member.getName());
        statement.setString(3, member.getPhone());
        statement.setString(4, member.getEmail());
        statement.setString(5, member.getGender());
    }

    private boolean hasMatchingActiveSubscription(Connection connection, Member member) throws SQLException {
        String sql = "SELECT package_id, start_date, end_date FROM subscriptions "
                + "WHERE member_id = ? AND status = 'ACTIVE' ORDER BY sub_id DESC LIMIT 1";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, member.getId());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return false;
                java.sql.Date startDate = result.getDate("start_date");
                java.sql.Date endDate = result.getDate("end_date");
                return result.getInt("package_id") == member.getPackageId()
                        && startDate != null && startDate.toLocalDate().equals(member.getStartDate())
                        && endDate != null && endDate.toLocalDate().equals(member.getEndDate());
            }
        }
    }

    private void insertSubscription(Connection connection, int memberId, Member member,
            Integer createdBy) throws SQLException {
        try (PreparedStatement expire = connection.prepareStatement(
                "UPDATE subscriptions SET status = 'EXPIRED' WHERE member_id = ? AND status = 'ACTIVE'")) {
            expire.setInt(1, memberId);
            expire.executeUpdate();
        }
        String sql = "INSERT INTO subscriptions "
                + "(member_id, package_id, created_by, start_date, end_date, price_paid, status) "
                + "SELECT ?, package_id, ?, ?, ?, price, 'ACTIVE' FROM packages WHERE package_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, memberId);
            if (createdBy == null) statement.setNull(2, java.sql.Types.INTEGER);
            else statement.setInt(2, createdBy);
            statement.setDate(3, java.sql.Date.valueOf(member.getStartDate()));
            statement.setDate(4, java.sql.Date.valueOf(member.getEndDate()));
            statement.setInt(5, member.getPackageId());
            if (statement.executeUpdate() == 0) {
                throw new SQLException("Không tìm thấy gói tập để tạo đăng ký.");
            }
        }
    }
}
