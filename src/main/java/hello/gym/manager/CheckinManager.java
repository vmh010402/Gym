package hello.gym.manager;

import hello.gym.dao.CheckinDAO;
import hello.gym.dao.MemberDAO;
import hello.gym.model.CheckinLog;
import hello.gym.model.Member;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class CheckinManager {
    private final CheckinDAO checkinDAO = new CheckinDAO();
    private final MemberDAO memberDAO = new MemberDAO();
    private final MemberManager memberManager = new MemberManager();

    public List<CheckinLog> getHistory(boolean todayOnly) throws SQLException {
        return checkinDAO.findAll(todayOnly);
    }

    public CheckinOutcome checkIn(String code) throws SQLException {
        if (code == null || code.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập hoặc quét Mã QR / ID hội viên!");
        }
        String normalizedCode = code.trim();
        Member member = memberDAO.findByCode(normalizedCode);
        if (member == null && normalizedCode.matches("\\d+")) {
            member = memberDAO.findById(Integer.parseInt(normalizedCode));
        }
        if (member == null) return null;

        long daysLeft = memberManager.getDaysRemaining(member.getEndDate());
        String status = daysLeft < 0 ? "Từ chối (Hết hạn)" : "Hợp lệ";
        String note = daysLeft < 0
                ? "Thẻ đã hết hạn " + Math.abs(daysLeft) + " ngày"
                : daysLeft <= 7 ? "Sắp hết hạn (còn " + daysLeft + " ngày)" : "Còn " + daysLeft + " ngày";
        checkinDAO.insert(member.getId(), status, note);
        return new CheckinOutcome(member, daysLeft, status, note);
    }

    public static final class CheckinOutcome {
        private final Member member;
        private final long daysLeft;
        private final String status;
        private final String note;

        public CheckinOutcome(Member member, long daysLeft, String status, String note) {
            this.member = member;
            this.daysLeft = daysLeft;
            this.status = status;
            this.note = note;
        }

        public Member getMember() { return member; }
        public long getDaysLeft() { return daysLeft; }
        public String getStatus() { return status; }
        public String getNote() { return note; }
        public LocalDate getEndDate() { return member.getEndDate(); }
    }
}
