package hello.gym.model;

import java.time.LocalDateTime;

public class CheckinLog {
    private int id;
    private int memberId;
    private LocalDateTime checkinTime;
    private String status;
    private String note;
    private String memberCode;
    private String memberName;
    private String packageName;

    public CheckinLog() {
    }

    public CheckinLog(int id, int memberId, LocalDateTime checkinTime, String status, String note) {
        this.id = id;
        this.memberId = memberId;
        this.checkinTime = checkinTime;
        this.status = status;
        this.note = note;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getMemberId() { return memberId; }
    public void setMemberId(int memberId) { this.memberId = memberId; }
    public LocalDateTime getCheckinTime() { return checkinTime; }
    public void setCheckinTime(LocalDateTime checkinTime) { this.checkinTime = checkinTime; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getMemberCode() { return memberCode; }
    public void setMemberCode(String memberCode) { this.memberCode = memberCode; }
    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }
    public String getPackageName() { return packageName; }
    public void setPackageName(String packageName) { this.packageName = packageName; }
}
