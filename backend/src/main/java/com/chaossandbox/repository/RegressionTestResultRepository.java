package com.chaossandbox.repository;

import com.chaossandbox.entity.RegressionTestResult;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RegressionTestResultRepository
        extends JpaRepository<RegressionTestResult, Long> {
}
