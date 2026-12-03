package hello.gym.manager;

import hello.gym.dao.ExpiryDAO;
import hello.gym.model.GymPackage;
import hello.gym.model.Member;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ExpiryManager {
    private final ExpiryDAO expiryDAO = new ExpiryDAO();
    private final MemberManager memberManager = new MemberManager();

    public ExpirySummary getMembers(String filter) throws SQLException {
        List<ExpiryEntry> entries = new ArrayList<>();
        int total = 0;
        int active = 0;
        int expiringSoon = 0;
        int expired = 0;
        for (Member member : expiryDAO.findMembers()) {
            long daysLeft = memberManager.getDaysRemaining(member.getEndDate());
            total++;
            if (daysLeft < 0) expired++;
            else {
                active++;
                if (daysLeft <= 7) expiringSoon++;
            }
            boolean matches = "Tất cả".equals(filter)
                    || ("Còn hạn".equals(filter) && daysLeft >= 0)
                    || ("Sắp hết hạn (<= 7 ngày)".equals(filter) && daysLeft >= 0 && daysLeft <= 7)
                    || ("Đã hết hạn".equals(filter) && daysLeft < 0);
            if (matches) {
                entries.add(new ExpiryEntry(member, daysLeft,
                        memberManager.getCardStatus(member.getEndDate())));
            }
        }
        return new ExpirySummary(entries, total, active, expiringSoon, expired);
    }

    public Renewal renew(int memberId, LocalDate startDate, LocalDate endDate,
            GymPackage gymPackage) throws SQLException {
        if (memberId <= 0 || endDate == null || gymPackage == null) {
            throw new IllegalArgumentException("Vui lòng chọn hội viên và gói tập hợp lệ.");
        }
        LocalDate today = LocalDate.now();
        LocalDate newStart = endDate.isBefore(today) ? today : startDate;
        LocalDate newEnd = (endDate.isBefore(today) ? today : endDate)
                .plusDays(gymPackage.getDurationDays());
        if (expiryDAO.renew(memberId, gymPackage.getId(), newStart, newEnd) > 0) {
            return new Renewal(newStart, newEnd);
        }
        return null;
    }

    public static final class ExpiryEntry {
        private final Member member;
        private final long daysLeft;
        private final String status;

        public ExpiryEntry(Member member, long daysLeft, String status) {
            this.member = member;
            this.daysLeft = daysLeft;
            this.status = status;
        }

        public Member getMember() { return member; }
        public long getDaysLeft() { return daysLeft; }
        public String getStatus() { return status; }
    }

    public static final class ExpirySummary {
        private final List<ExpiryEntry> entries;
        private final int total;
        private final int active;
        private final int expiringSoon;
        private final int expired;

        public ExpirySummary(List<ExpiryEntry> entries, int total, int active, int expiringSoon, int expired) {
            this.entries = entries;
            this.total = total;
            this.active = active;
            this.expiringSoon = expiringSoon;
            this.expired = expired;
        }

        public List<ExpiryEntry> getEntries() { return entries; }
        public int getTotal() { return total; }
        public int getActive() { return active; }
        public int getExpiringSoon() { return expiringSoon; }
        public int getExpired() { return expired; }
    }

    public static final class Renewal {
        private final LocalDate startDate;
        private final LocalDate endDate;

        public Renewal(LocalDate startDate, LocalDate endDate) {
            this.startDate = startDate;
            this.endDate = endDate;
        }

        public LocalDate getStartDate() { return startDate; }
        public LocalDate getEndDate() { return endDate; }
    }
}
