package com.chaossandbox.repository;

import com.chaossandbox.entity.TrafficLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TrafficLogRepository extends JpaRepository<TrafficLog, Long> {

    // Existing sandbox-specific query
    List<TrafficLog> findBySandboxIdOrderByCreatedAtDesc(Long sandboxId);

    // Existing method-specific query
    List<TrafficLog> findByMethodOrderByCreatedAtDesc(String method);

    // Existing global count methods (will no longer be used by secured service)
    long countBySuccessful(Boolean successful);

    // Owner-scoped traffic log queries
    List<TrafficLog> findBySandbox_Owner_IdOrderByCreatedAtDesc(Long ownerId);

    List<TrafficLog> findBySandbox_IdAndSandbox_Owner_IdOrderByCreatedAtDesc(
            Long sandboxId,
            Long ownerId
    );

    List<TrafficLog> findByMethodAndSandbox_Owner_IdOrderByCreatedAtDesc(
            String method,
            Long ownerId
    );

    // Owner-scoped success/failure counts
    long countBySuccessfulAndSandbox_Owner_Id(
            Boolean successful,
            Long ownerId
    );
}
