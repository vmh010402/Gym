package hello.gym.model;

import java.time.LocalDate;

public class Member {
    private int id;
    private String memberCode;
    private String name;
    private String phone;
    private String email;
    private Integer packageId;
    private LocalDate startDate;
    private LocalDate endDate;
    private String packageName;
    private String gender;
    private String status;

    public Member() {
    }

    public Member(int id, String memberCode, String name, String phone, String email,
            Integer packageId, LocalDate startDate, LocalDate endDate) {
        this.id = id;
        this.memberCode = memberCode;
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.packageId = packageId;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getMemberCode() { return memberCode; }
    public void setMemberCode(String memberCode) { this.memberCode = memberCode; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Integer getPackageId() { return packageId; }
    public void setPackageId(Integer packageId) { this.packageId = packageId; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public String getPackageName() { return packageName; }
    public void setPackageName(String packageName) { this.packageName = packageName; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
