package com.chaossandbox.repository;

import com.chaossandbox.entity.Sandbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SandboxRepository extends JpaRepository<Sandbox, Long> {

    // Retrieve sandboxes belonging to a specific user
    List<Sandbox> findByOwner_Id(Long ownerId);

    // Retrieve a sandbox only if it belongs to the specified user
    Optional<Sandbox> findByIdAndOwner_Id(Long id, Long ownerId);

}
