package com.chaossandbox.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "regression_test_results")
public class RegressionTestResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "regression_run_id", nullable = false)
    private RegressionTestRun regressionTestRun;

    private Long contractId;

    private String contractName;

    private String endpoint;

    private String method;

    private int expectedStatus;

    private int actualStatus;

    private boolean statusPassed;

    private boolean schemaPassed;

    private boolean passed;

    private String result;

    private long latencyMs;

    @Column(columnDefinition = "LONGTEXT")
    private String responseBody;

    @Column(columnDefinition = "LONGTEXT")
    private String validationErrors;

    public Long getId() {
        return id;
    }

    public RegressionTestRun getRegressionTestRun() {
        return regressionTestRun;
    }

    public void setRegressionTestRun(
            RegressionTestRun regressionTestRun) {
        this.regressionTestRun = regressionTestRun;
    }

    public Long getContractId() {
        return contractId;
    }

    public void setContractId(Long contractId) {
        this.contractId = contractId;
    }

    public String getContractName() {
        return contractName;
    }

    public void setContractName(String contractName) {
        this.contractName = contractName;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public int getExpectedStatus() {
        return expectedStatus;
    }

    public void setExpectedStatus(int expectedStatus) {
        this.expectedStatus = expectedStatus;
    }

    public int getActualStatus() {
        return actualStatus;
    }

    public void setActualStatus(int actualStatus) {
        this.actualStatus = actualStatus;
    }

    public boolean isStatusPassed() {
        return statusPassed;
    }

    public void setStatusPassed(boolean statusPassed) {
        this.statusPassed = statusPassed;
    }

    public boolean isSchemaPassed() {
        return schemaPassed;
    }

    public void setSchemaPassed(boolean schemaPassed) {
        this.schemaPassed = schemaPassed;
    }

    public boolean isPassed() {
        return passed;
    }

    public void setPassed(boolean passed) {
        this.passed = passed;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public long getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(long latencyMs) {
        this.latencyMs = latencyMs;
    }

    public String getResponseBody() {
        return responseBody;
    }

    public void setResponseBody(String responseBody) {
        this.responseBody = responseBody;
    }

    public String getValidationErrors() {
        return validationErrors;
    }

    public void setValidationErrors(String validationErrors) {
        this.validationErrors = validationErrors;
    }
}
