package com.chaossandbox.repository;

import com.chaossandbox.entity.ApiContract;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ApiContractRepository
        extends JpaRepository<ApiContract, Long> {

    // Get all contracts belonging to a sandbox
    List<ApiContract> findBySandboxId(Long sandboxId);

    // Get enabled contracts belonging to a sandbox
    List<ApiContract> findBySandboxIdAndEnabledTrue(Long sandboxId);

    // Find a contract by ID and sandbox ID
    Optional<ApiContract> findByIdAndSandboxId(
            Long id,
            Long sandboxId
    );

    // Check whether a contract name already exists in a sandbox
    boolean existsBySandboxIdAndNameIgnoreCase(
            Long sandboxId,
            String name
    );
}
