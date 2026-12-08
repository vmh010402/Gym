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

        long daysLeft = member.getEndDate() == null
                ? -1 : memberManager.getDaysRemaining(member.getEndDate());
        String result;
        String note;
        if ("LOCKED".equals(member.getStatus())) {
            result = "LOCKED";
            note = "Tài khoản hội viên đang bị khóa";
        } else if (member.getPackageId() == null || member.getEndDate() == null) {
            result = "NO_PACKAGE";
            note = "Hội viên chưa có gói tập";
        } else if (daysLeft < 0) {
            result = "EXPIRED";
            note = "Thẻ đã hết hạn " + Math.abs(daysLeft) + " ngày";
        } else {
            result = "SUCCESS";
            note = daysLeft <= 7 ? "Sắp hết hạn (còn " + daysLeft + " ngày)" : "Còn " + daysLeft + " ngày";
        }
        checkinDAO.insert(member.getId(), result, note);
        return new CheckinOutcome(member, daysLeft, result, note);
    }

    public static final class CheckinOutcome {
        private final Member member;
        private final long daysLeft;
        private final String result;
        private final String note;

        public CheckinOutcome(Member member, long daysLeft, String result, String note) {
            this.member = member;
            this.daysLeft = daysLeft;
            this.result = result;
            this.note = note;
        }

        public Member getMember() { return member; }
        public long getDaysLeft() { return daysLeft; }
        public String getResult() { return result; }
        public String getStatus() {
            switch (result) {
                case "SUCCESS": return "Hợp lệ";
                case "EXPIRED": return "Từ chối (Hết hạn)";
                case "LOCKED": return "Từ chối (Đã khóa)";
                default: return "Từ chối (Chưa có gói)";
            }
        }
        public String getNote() { return note; }
        public LocalDate getEndDate() { return member.getEndDate(); }
    }
}
