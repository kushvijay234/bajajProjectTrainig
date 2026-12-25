package com.bajaj.office.hr.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "hr_expenses")
public class HrExpense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String expenseCode;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 500)
    private String purpose;

    @Column(nullable = false, length = 35)
    private String category;

    @Column(nullable = false, length = 30)
    private String departmentName = "HR";

    @Column(length = 150)
    private String eventOrProgramName;

    private Integer employeeCount;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate expenseDate;

    @Column(nullable = false, length = 100)
    private String requestedBy;

    @Column(nullable = false, length = 30)
    private String status = "INITIATED";

    @Column(length = 100)
    private String hrHeadApprovedBy;

    private LocalDateTime hrHeadApprovedAt;

    @Column(length = 250)
    private String approvalRemarks;

    @Column(length = 100)
    private String financeVerifiedBy;

    private LocalDateTime financeVerifiedAt;

    @Column(length = 250)
    private String financeRemarks;

    @Column(length = 250)
    private String rejectionReason;

    @OneToOne(mappedBy = "expense", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private HrPayment payment;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public HrExpense() {
    }

    @PrePersist
    public void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getExpenseCode() {
        return expenseCode;
    }

    public void setExpenseCode(String expenseCode) {
        this.expenseCode = expenseCode;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }

    public String getEventOrProgramName() {
        return eventOrProgramName;
    }

    public void setEventOrProgramName(String eventOrProgramName) {
        this.eventOrProgramName = eventOrProgramName;
    }

    public Integer getEmployeeCount() {
        return employeeCount;
    }

    public void setEmployeeCount(Integer employeeCount) {
        this.employeeCount = employeeCount;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public void setExpenseDate(LocalDate expenseDate) {
        this.expenseDate = expenseDate;
    }

    public String getRequestedBy() {
        return requestedBy;
    }

    public void setRequestedBy(String requestedBy) {
        this.requestedBy = requestedBy;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getHrHeadApprovedBy() {
        return hrHeadApprovedBy;
    }

    public void setHrHeadApprovedBy(String hrHeadApprovedBy) {
        this.hrHeadApprovedBy = hrHeadApprovedBy;
    }

    public LocalDateTime getHrHeadApprovedAt() {
        return hrHeadApprovedAt;
    }

    public void setHrHeadApprovedAt(LocalDateTime hrHeadApprovedAt) {
        this.hrHeadApprovedAt = hrHeadApprovedAt;
    }

    public String getApprovalRemarks() {
        return approvalRemarks;
    }

    public void setApprovalRemarks(String approvalRemarks) {
        this.approvalRemarks = approvalRemarks;
    }

    public String getFinanceVerifiedBy() {
        return financeVerifiedBy;
    }

    public void setFinanceVerifiedBy(String financeVerifiedBy) {
        this.financeVerifiedBy = financeVerifiedBy;
    }

    public LocalDateTime getFinanceVerifiedAt() {
        return financeVerifiedAt;
    }

    public void setFinanceVerifiedAt(LocalDateTime financeVerifiedAt) {
        this.financeVerifiedAt = financeVerifiedAt;
    }

    public String getFinanceRemarks() {
        return financeRemarks;
    }

    public void setFinanceRemarks(String financeRemarks) {
        this.financeRemarks = financeRemarks;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public HrPayment getPayment() {
        return payment;
    }

    public void setPayment(HrPayment payment) {
        this.payment = payment;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
