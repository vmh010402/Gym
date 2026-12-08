package hello.gym.dao;

import hello.gym.model.Member;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ExpiryDAO {
    private final MemberDAO memberDAO = new MemberDAO();

    public List<Member> findMembers() throws SQLException {
        List<Member> members = memberDAO.findAll("");
        members.sort((first, second) -> {
            if (first.getEndDate() == null) return second.getEndDate() == null ? 0 : 1;
            if (second.getEndDate() == null) return -1;
            return first.getEndDate().compareTo(second.getEndDate());
        });
        return members;
    }

    public int renew(int memberId, int packageId, java.time.LocalDate startDate,
            java.time.LocalDate endDate) throws SQLException {
        return renew(memberId, packageId, startDate, endDate, null);
    }

    public int renew(int memberId, int packageId, java.time.LocalDate startDate,
            java.time.LocalDate endDate, Integer createdBy) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement expire = connection.prepareStatement(
                        "UPDATE subscriptions SET status = 'EXPIRED' "
                                + "WHERE member_id = ? AND status = 'ACTIVE'")) {
                    expire.setInt(1, memberId);
                    expire.executeUpdate();
                }
                String sql = "INSERT INTO subscriptions "
                        + "(member_id, package_id, created_by, start_date, end_date, price_paid, status) "
                        + "SELECT ?, package_id, ?, ?, ?, price, 'ACTIVE' "
                        + "FROM packages WHERE package_id = ?";
                int inserted;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setInt(1, memberId);
                    if (createdBy == null) statement.setNull(2, java.sql.Types.INTEGER);
                    else statement.setInt(2, createdBy);
                    statement.setDate(3, java.sql.Date.valueOf(startDate));
                    statement.setDate(4, java.sql.Date.valueOf(endDate));
                    statement.setInt(5, packageId);
                    inserted = statement.executeUpdate();
                }
                if (inserted == 0) {
                    throw new SQLException("Không tìm thấy gói tập để tạo đăng ký.");
                }
                connection.commit();
                return inserted;
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        }
    }
}
