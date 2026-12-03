package hello.gym.manager;

import hello.gym.dao.MemberDAO;
import hello.gym.model.Member;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class MemberManager {
    private final MemberDAO memberDAO = new MemberDAO();

    public int getNextMemberId() throws SQLException {
        return memberDAO.nextId();
    }

    public List<Member> getMembers(String keyword) throws SQLException {
        return memberDAO.findAll(keyword == null ? "" : keyword.trim());
    }

    public int save(int id, String code, String name, String phone, String email,
            int packageId, int durationDays, LocalDate startDate) throws SQLException {
        if (code == null || code.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập hoặc tạo Mã QR/ID hội viên!");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập họ tên hội viên!");
        }
        if (packageId <= 0 || durationDays <= 0 || startDate == null) {
            throw new IllegalArgumentException("Thông tin gói tập hoặc ngày bắt đầu không hợp lệ.");
        }
        Member member = new Member(id, code.trim(), name.trim(), phone, email, packageId,
                startDate, calculateEndDate(startDate, durationDays));
        return id > 0 ? memberDAO.update(member) : memberDAO.insert(member);
    }

    public int delete(int id) throws SQLException {
        if (id <= 0) throw new IllegalArgumentException("Hội viên không hợp lệ.");
        return memberDAO.delete(id);
    }

    public LocalDate calculateEndDate(LocalDate startDate, int durationDays) {
        if (startDate == null || durationDays <= 0) {
            throw new IllegalArgumentException("Ngày bắt đầu hoặc thời hạn gói không hợp lệ.");
        }
        return startDate.plusDays(durationDays);
    }

    public String getCardStatus(LocalDate endDate) {
        long days = getDaysRemaining(endDate);
        if (days < 0) return "Đã hết hạn";
        if (days <= 7) return "Sắp hết hạn (" + days + " ngày)";
        return "Còn hạn (" + days + " ngày)";
    }

    public long getDaysRemaining(LocalDate endDate) {
        return ChronoUnit.DAYS.between(LocalDate.now(), endDate);
    }

    public String getNextMemberCode() throws SQLException {
        return String.format("GYM%03d", getNextMemberId());
    }

    public LocalDate parseStartDate(String value) {
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "Ngày bắt đầu phải đúng định dạng yyyy-MM-dd (ví dụ: 2026-12-01)!");
        }
    }
}
