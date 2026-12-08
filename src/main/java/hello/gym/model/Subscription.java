package hello.gym.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Subscription {
    private int subId;
    private int memberId;
    private int packageId;
    private Integer createdBy;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal pricePaid;
    private String status;

    public Subscription() {
    }

    public Subscription(int subId, int memberId, int packageId, Integer createdBy,
            LocalDate startDate, LocalDate endDate, BigDecimal pricePaid, String status) {
        this.subId = subId;
        this.memberId = memberId;
        this.packageId = packageId;
        this.createdBy = createdBy;
        this.startDate = startDate;
        this.endDate = endDate;
        this.pricePaid = pricePaid;
        this.status = status;
    }

    public int getSubId() { return subId; }
    public void setSubId(int subId) { this.subId = subId; }
    public int getMemberId() { return memberId; }
    public void setMemberId(int memberId) { this.memberId = memberId; }
    public int getPackageId() { return packageId; }
    public void setPackageId(int packageId) { this.packageId = packageId; }
    public Integer getCreatedBy() { return createdBy; }
    public void setCreatedBy(Integer createdBy) { this.createdBy = createdBy; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public BigDecimal getPricePaid() { return pricePaid; }
    public void setPricePaid(BigDecimal pricePaid) { this.pricePaid = pricePaid; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
