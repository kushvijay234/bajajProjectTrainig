package com.bajaj.office.employee.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "employee_expense_claims")
public class EmployeeExpenseClaim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String claimCode;

    @Column(nullable = false, length = 40)
    private String employeeId;

    @Column(nullable = false, length = 100)
    private String employeeName;

    @Column(nullable = false, length = 30)
    private String departmentName = "EMPLOYEE";

    @Column(nullable = false, length = 35)
    private String category;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 500)
    private String businessPurpose;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate expenseDate;

    @Column(nullable = false, length = 30)
    private String status = "SUBMITTED";

    @Column(length = 100)
    private String managerVerifiedBy;

    private LocalDateTime managerVerifiedAt;

    @Column(length = 250)
    private String managerRemarks;

    @Column(length = 100)
    private String hrApprovedBy;

    private LocalDateTime hrApprovedAt;

    @Column(length = 250)
    private String hrRemarks;

    @Column(length = 100)
    private String adminApprovedBy;

    private LocalDateTime adminApprovedAt;

    @Column(length = 250)
    private String adminRemarks;

    @Column(length = 100)
    private String financeVerifiedBy;

    private LocalDateTime financeVerifiedAt;

    @Column(length = 250)
    private String financeRemarks;

    @Column(length = 100)
    private String approvedBy;

    private LocalDateTime approvedAt;

    @Column(length = 250)
    private String approvalRemarks;

    @Column(length = 250)
    private String rejectionReason;

    @OneToOne(mappedBy = "claim", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private ClaimPayment payment;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public EmployeeExpenseClaim() {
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

    public String getClaimCode() {
        return claimCode;
    }

    public void setClaimCode(String claimCode) {
        this.claimCode = claimCode;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(String employeeId) {
        this.employeeId = employeeId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getBusinessPurpose() {
        return businessPurpose;
    }

    public void setBusinessPurpose(String businessPurpose) {
        this.businessPurpose = businessPurpose;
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

    public String getManagerVerifiedBy() {
        return managerVerifiedBy;
    }

    public void setManagerVerifiedBy(String managerVerifiedBy) {
        this.managerVerifiedBy = managerVerifiedBy;
    }

    public LocalDateTime getManagerVerifiedAt() {
        return managerVerifiedAt;
    }

    public void setManagerVerifiedAt(LocalDateTime managerVerifiedAt) {
        this.managerVerifiedAt = managerVerifiedAt;
    }

    public String getManagerRemarks() {
        return managerRemarks;
    }

    public void setManagerRemarks(String managerRemarks) {
        this.managerRemarks = managerRemarks;
    }

    public String getHrApprovedBy() {
        return hrApprovedBy;
    }

    public void setHrApprovedBy(String hrApprovedBy) {
        this.hrApprovedBy = hrApprovedBy;
    }

    public LocalDateTime getHrApprovedAt() {
        return hrApprovedAt;
    }

    public void setHrApprovedAt(LocalDateTime hrApprovedAt) {
        this.hrApprovedAt = hrApprovedAt;
    }

    public String getHrRemarks() {
        return hrRemarks;
    }

    public void setHrRemarks(String hrRemarks) {
        this.hrRemarks = hrRemarks;
    }

    public String getAdminApprovedBy() {
        return adminApprovedBy;
    }

    public void setAdminApprovedBy(String adminApprovedBy) {
        this.adminApprovedBy = adminApprovedBy;
    }

    public LocalDateTime getAdminApprovedAt() {
        return adminApprovedAt;
    }

    public void setAdminApprovedAt(LocalDateTime adminApprovedAt) {
        this.adminApprovedAt = adminApprovedAt;
    }

    public String getAdminRemarks() {
        return adminRemarks;
    }

    public void setAdminRemarks(String adminRemarks) {
        this.adminRemarks = adminRemarks;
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

    public String getApprovedBy() {
        return approvedBy;
    }

    public void setApprovedBy(String approvedBy) {
        this.approvedBy = approvedBy;
    }

    public LocalDateTime getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(LocalDateTime approvedAt) {
        this.approvedAt = approvedAt;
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

    public ClaimPayment getPayment() {
        return payment;
    }

    public void setPayment(ClaimPayment payment) {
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
