package com.bajaj.office.admin.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "admin_expenses")
public class AdminExpense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String expenseCode;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 500)
    private String purpose;

    @Column(nullable = false, length = 30)
    private String category;

    @Column(nullable = false, length = 30)
    private String departmentName = "ADMIN";

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate expenseDate;

    @Column(nullable = false, length = 30)
    private String status = "INITIATED";

    @Column(nullable = false)
    private boolean budgetVerified = false;

    @Column(nullable = false, length = 100)
    private String requestedBy;

    @Column(length = 100)
    private String deptHeadApprovedBy;

    private LocalDateTime deptHeadApprovedAt;

    @Column(length = 100)
    private String financeApprovedBy;

    private LocalDateTime financeApprovedAt;

    @Column(length = 250)
    private String approvalRemarks;

    @Column(length = 250)
    private String rejectionReason;

    @Column(length = 500)
    private String executionNotes;

    private LocalDateTime executedAt;

    @Column(length = 100)
    private String financeVerifiedBy;

    private LocalDateTime financeVerifiedAt;

    @Column(length = 300)
    private String financeVerificationRemarks;

    @OneToOne(mappedBy = "expense", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private PaymentRecord payment;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public AdminExpense() {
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isBudgetVerified() {
        return budgetVerified;
    }

    public void setBudgetVerified(boolean budgetVerified) {
        this.budgetVerified = budgetVerified;
    }

    public String getRequestedBy() {
        return requestedBy;
    }

    public void setRequestedBy(String requestedBy) {
        this.requestedBy = requestedBy;
    }

    public String getDeptHeadApprovedBy() {
        return deptHeadApprovedBy;
    }

    public void setDeptHeadApprovedBy(String deptHeadApprovedBy) {
        this.deptHeadApprovedBy = deptHeadApprovedBy;
    }

    public LocalDateTime getDeptHeadApprovedAt() {
        return deptHeadApprovedAt;
    }

    public void setDeptHeadApprovedAt(LocalDateTime deptHeadApprovedAt) {
        this.deptHeadApprovedAt = deptHeadApprovedAt;
    }

    public String getFinanceApprovedBy() {
        return financeApprovedBy;
    }

    public void setFinanceApprovedBy(String financeApprovedBy) {
        this.financeApprovedBy = financeApprovedBy;
    }

    public LocalDateTime getFinanceApprovedAt() {
        return financeApprovedAt;
    }

    public void setFinanceApprovedAt(LocalDateTime financeApprovedAt) {
        this.financeApprovedAt = financeApprovedAt;
    }

    public String getApprovalRemarks() {
        return approvalRemarks;
    }

    public void setApprovalRemarks(String approvalRemarks) {
        this.approvalRemarks = approvalRemarks;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public String getExecutionNotes() {
        return executionNotes;
    }

    public void setExecutionNotes(String executionNotes) {
        this.executionNotes = executionNotes;
    }

    public LocalDateTime getExecutedAt() {
        return executedAt;
    }

    public void setExecutedAt(LocalDateTime executedAt) {
        this.executedAt = executedAt;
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

    public String getFinanceVerificationRemarks() {
        return financeVerificationRemarks;
    }

    public void setFinanceVerificationRemarks(String financeVerificationRemarks) {
        this.financeVerificationRemarks = financeVerificationRemarks;
    }

    public PaymentRecord getPayment() {
        return payment;
    }

    public void setPayment(PaymentRecord payment) {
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
