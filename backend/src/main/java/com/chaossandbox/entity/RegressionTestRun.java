package com.chaossandbox.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "regression_test_runs")
public class RegressionTestRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sandbox_id", nullable = false)
    private Sandbox sandbox;

    private int totalContracts;

    private int passedContracts;

    private int failedContracts;

    private double passPercentage;

    @Column(length = 30)
    private String overallResult;

    private LocalDateTime executedAt;

    @OneToMany(
            mappedBy = "regressionTestRun",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<RegressionTestResult> results = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        executedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Sandbox getSandbox() {
        return sandbox;
    }

    public void setSandbox(Sandbox sandbox) {
        this.sandbox = sandbox;
    }

    public int getTotalContracts() {
        return totalContracts;
    }

    public void setTotalContracts(int totalContracts) {
        this.totalContracts = totalContracts;
    }

    public int getPassedContracts() {
        return passedContracts;
    }

    public void setPassedContracts(int passedContracts) {
        this.passedContracts = passedContracts;
    }

    public int getFailedContracts() {
        return failedContracts;
    }

    public void setFailedContracts(int failedContracts) {
        this.failedContracts = failedContracts;
    }

    public double getPassPercentage() {
        return passPercentage;
    }

    public void setPassPercentage(double passPercentage) {
        this.passPercentage = passPercentage;
    }

    public String getOverallResult() {
        return overallResult;
    }

    public void setOverallResult(String overallResult) {
        this.overallResult = overallResult;
    }

    public LocalDateTime getExecutedAt() {
        return executedAt;
    }

    public List<RegressionTestResult> getResults() {
        return results;
    }

    public void addResult(RegressionTestResult result) {
        results.add(result);
        result.setRegressionTestRun(this);
    }
}
