package hello.gym.manager;

import hello.gym.dao.MemberDAO;
import hello.gym.model.Member;
import hello.gym.model.User;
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

    public Member findById(int id) throws SQLException {
        return id > 0 ? memberDAO.findById(id) : null;
    }

    public Member findExistingMember(String code, String phone) throws SQLException {
        if (code != null && !code.trim().isEmpty()) {
            Member byCode = memberDAO.findByCode(code.trim());
            if (byCode != null) {
                return byCode;
            }
        }
        if (phone != null && !phone.trim().isEmpty()) {
            Member byPhone = memberDAO.findByPhone(phone.trim());
            if (byPhone != null) {
                return byPhone;
            }
        }
        return null;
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
        if (id <= 0) {
            Member member = new Member(0, code.trim(), name.trim(), phone, email, packageId,
                    startDate, calculateEndDate(startDate, durationDays));
            return memberDAO.insert(member, currentUserId());
        }

        Member existing = memberDAO.findById(id);
        if (existing == null) {
            throw new IllegalArgumentException("Không tìm thấy hội viên cần cập nhật.");
        }
        boolean samePackage = existing.getPackageId() != null && existing.getPackageId().equals(packageId);
        boolean sameStartDate = existing.getStartDate() != null && existing.getStartDate().equals(startDate);
        boolean active = existing.getEndDate() != null && getDaysRemaining(existing.getEndDate()) >= 0;

        LocalDate finalStartDate;
        LocalDate finalEndDate;
        if (samePackage && sameStartDate) {
            finalStartDate = existing.getStartDate();
            finalEndDate = existing.getEndDate();
        } else if (!samePackage && active) {
            finalStartDate = existing.getStartDate() != null ? existing.getStartDate() : startDate;
            finalEndDate = existing.getEndDate().plusDays(durationDays);
        } else {
            finalStartDate = startDate;
            finalEndDate = calculateEndDate(startDate, durationDays);
        }

        Member member = new Member(id, code.trim(), name.trim(), phone, email, packageId,
                finalStartDate, finalEndDate);
        return memberDAO.update(member, currentUserId());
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
        if (endDate == null) return "Chưa đăng ký";
        long days = getDaysRemaining(endDate);
        if (days < 0) return "Đã hết hạn";
        if (days <= 7) return "Sắp hết hạn (" + days + " ngày)";
        return "Còn hạn (" + days + " ngày)";
    }

    public long getDaysRemaining(LocalDate endDate) {
        if (endDate == null) return Long.MIN_VALUE;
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

    private Integer currentUserId() {
        User user = SessionManager.getCurrentUser();
        return user == null ? null : user.getUserId();
    }
}
