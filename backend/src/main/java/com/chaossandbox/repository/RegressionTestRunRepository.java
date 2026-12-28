package com.chaossandbox.repository;

import com.chaossandbox.entity.RegressionTestRun;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;
import java.util.Optional;

public interface RegressionTestRunRepository
        extends JpaRepository<RegressionTestRun, Long> {

    List<RegressionTestRun> findBySandbox_IdOrderByExecutedAtDesc(
            Long sandboxId
    );

    @EntityGraph(attributePaths = "results")
    Optional<RegressionTestRun> findByIdAndSandbox_Id(
            Long id,
            Long sandboxId
    );

    // Owner-scoped regression history
    List<RegressionTestRun> findBySandbox_IdAndSandbox_Owner_IdOrderByExecutedAtDesc(
            Long sandboxId,
            Long ownerId
    );

    @EntityGraph(attributePaths = "results")
    Optional<RegressionTestRun> findByIdAndSandbox_IdAndSandbox_Owner_Id(
            Long id,
            Long sandboxId,
            Long ownerId
    );
}
