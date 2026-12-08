package hello.gym.manager;

import hello.gym.dao.ExpiryDAO;
import hello.gym.dao.MemberDAO;
import hello.gym.model.GymPackage;
import hello.gym.model.Member;
import hello.gym.model.User;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ExpiryManager {
    private final ExpiryDAO expiryDAO = new ExpiryDAO();
    private final MemberDAO memberDAO = new MemberDAO();
    private final MemberManager memberManager = new MemberManager();

    public ExpirySummary getMembers(String filter) throws SQLException {
        List<ExpiryEntry> entries = new ArrayList<>();
        int total = 0;
        int active = 0;
        int expiringSoon = 0;
        int expired = 0;
        for (Member member : expiryDAO.findMembers()) {
            boolean hasSubscription = member.getEndDate() != null;
            long daysLeft = hasSubscription ? memberManager.getDaysRemaining(member.getEndDate()) : -1;
            total++;
            if (hasSubscription && daysLeft < 0) expired++;
            else if (hasSubscription) {
                active++;
                if (daysLeft <= 7) expiringSoon++;
            }
            boolean matches = "Tất cả".equals(filter)
                    || ("Còn hạn".equals(filter) && hasSubscription && daysLeft >= 0)
                    || ("Sắp hết hạn (<= 7 ngày)".equals(filter)
                            && hasSubscription && daysLeft >= 0 && daysLeft <= 7)
                    || ("Đã hết hạn".equals(filter) && hasSubscription && daysLeft < 0);
            if (matches) {
                entries.add(new ExpiryEntry(member, daysLeft,
                        memberManager.getCardStatus(member.getEndDate())));
            }
        }
        return new ExpirySummary(entries, total, active, expiringSoon, expired);
    }

    public RenewalPreview previewRenewal(int memberId, GymPackage gymPackage) throws SQLException {
        if (memberId <= 0 || gymPackage == null || gymPackage.getDurationDays() <= 0) {
            throw new IllegalArgumentException("Vui lòng chọn hội viên và gói tập hợp lệ.");
        }
        Member member = memberDAO.findById(memberId);
        if (member == null) {
            throw new IllegalArgumentException("Không tìm thấy hội viên trong hệ thống.");
        }
        LocalDate today = LocalDate.now();
        LocalDate currentEnd = member.getEndDate();
        long daysLeft = currentEnd == null ? -1 : memberManager.getDaysRemaining(currentEnd);
        boolean active = daysLeft >= 0;
        LocalDate newStart = active ? (member.getStartDate() != null ? member.getStartDate() : today) : today;
        LocalDate newEnd = (active ? currentEnd : today).plusDays(gymPackage.getDurationDays());
        boolean differentPackage = member.getPackageId() == null || !member.getPackageId().equals(gymPackage.getId());
        return new RenewalPreview(member, gymPackage, daysLeft, active, differentPackage, newStart, newEnd);
    }

    public Renewal renew(int memberId, GymPackage gymPackage) throws SQLException {
        RenewalPreview preview = previewRenewal(memberId, gymPackage);
        if (expiryDAO.renew(memberId, gymPackage.getId(), preview.getNewStart(), preview.getNewEnd(),
                currentUserId()) > 0) {
            return new Renewal(preview.getNewStart(), preview.getNewEnd());
        }
        return null;
    }

    public Renewal renew(int memberId, LocalDate startDate, LocalDate endDate,
            GymPackage gymPackage) throws SQLException {
        return renew(memberId, gymPackage);
    }

    private Integer currentUserId() {
        User user = SessionManager.getCurrentUser();
        return user == null ? null : user.getUserId();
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

    public static final class RenewalPreview {
        private final Member member;
        private final GymPackage gymPackage;
        private final long daysLeft;
        private final boolean active;
        private final boolean differentPackage;
        private final LocalDate newStart;
        private final LocalDate newEnd;

        public RenewalPreview(Member member, GymPackage gymPackage, long daysLeft,
                boolean active, boolean differentPackage, LocalDate newStart, LocalDate newEnd) {
            this.member = member;
            this.gymPackage = gymPackage;
            this.daysLeft = daysLeft;
            this.active = active;
            this.differentPackage = differentPackage;
            this.newStart = newStart;
            this.newEnd = newEnd;
        }

        public Member getMember() { return member; }
        public GymPackage getGymPackage() { return gymPackage; }
        public long getDaysLeft() { return daysLeft; }
        public boolean isActive() { return active; }
        public boolean isDifferentPackage() { return differentPackage; }
        public LocalDate getNewStart() { return newStart; }
        public LocalDate getNewEnd() { return newEnd; }

        public String buildConfirmMessage() {
            String memberLabel = member.getMemberCode() + " - " + member.getName();
            if (active) {
                StringBuilder sb = new StringBuilder();
                sb.append("Hội viên: ").append(memberLabel).append("\n");
                sb.append("Thẻ hiện tại vẫn còn ").append(daysLeft).append(" ngày (hết hạn: ")
                        .append(member.getEndDate()).append(")\n");
                sb.append("Gói hiện tại: ").append(member.getPackageName()).append("\n");
                sb.append("Gói đăng ký thêm: ").append(gymPackage.getName())
                        .append(" (+").append(gymPackage.getDurationDays()).append(" ngày)\n");
                if (differentPackage) {
                    sb.append("Lưu ý: Gói mới khác gói hiện tại, hệ thống sẽ chuyển sang gói mới và cộng dồn thời hạn.\n");
                }
                sb.append("Ngày hết hạn mới sau khi cộng dồn: ").append(newEnd).append("\n\n");
                sb.append("Bạn có chắc chắn muốn cộng dồn thời hạn thẻ?");
                return sb.toString();
            }
            return "Hội viên: " + memberLabel + "\n"
                    + "Thẻ đã hết hạn " + Math.abs(daysLeft) + " ngày (hết hạn cũ: " + member.getEndDate() + ")\n"
                    + "Gói gia hạn: " + gymPackage.getName() + " (" + gymPackage.getDurationDays() + " ngày)\n"
                    + "Thời hạn mới: " + newStart + " -> " + newEnd + "\n\n"
                    + "Xác nhận gia hạn thẻ cho hội viên này?";
        }
    }
}
