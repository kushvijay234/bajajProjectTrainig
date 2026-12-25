package com.bajaj.office.finance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "approval_audit_logs")
public class ApprovalAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "bill_id", nullable = false)
    private FinanceBill bill;

    @Column(nullable = false, length = 20)
    private String action;

    @Column(nullable = false, length = 100)
    private String actionBy;

    @Column(nullable = false, length = 20)
    private String sourceDepartment;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(length = 300)
    private String remarks;

    @Column(nullable = false, updatable = false)
    private LocalDateTime actionAt;

    public ApprovalAuditLog() {
    }

    @PrePersist
    public void onCreate() {
        this.actionAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public FinanceBill getBill() {
        return bill;
    }

    @Transient
    public Long getBillId() {
        return bill != null ? bill.getId() : null;
    }

    @Transient
    public String getBillCode() {
        return bill != null ? bill.getBillCode() : null;
    }

    public void setBill(FinanceBill bill) {
        this.bill = bill;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getActionBy() {
        return actionBy;
    }

    public void setActionBy(String actionBy) {
        this.actionBy = actionBy;
    }

    public String getSourceDepartment() {
        return sourceDepartment;
    }

    public void setSourceDepartment(String sourceDepartment) {
        this.sourceDepartment = sourceDepartment;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public LocalDateTime getActionAt() {
        return actionAt;
    }

    public void setActionAt(LocalDateTime actionAt) {
        this.actionAt = actionAt;
    }
}
