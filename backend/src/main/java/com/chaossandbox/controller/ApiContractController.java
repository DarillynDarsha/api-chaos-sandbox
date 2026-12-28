package com.chaossandbox.controller;

import com.chaossandbox.entity.ApiContract;
import com.chaossandbox.service.ApiContractService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sandboxes/{sandboxId}/contracts")
public class ApiContractController {

    private final ApiContractService apiContractService;

    public ApiContractController(ApiContractService apiContractService) {
        this.apiContractService = apiContractService;
    }

    // Create a new API contract
    @PostMapping
    public ResponseEntity<ApiContract> createContract(
            @PathVariable Long sandboxId,
            @RequestBody ApiContract contract) {

        ApiContract created = apiContractService.createContract(
                sandboxId,
                contract
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // Get all contracts for a sandbox
    @GetMapping
    public ResponseEntity<List<ApiContract>> getContracts(
            @PathVariable Long sandboxId) {

        return ResponseEntity.ok(
                apiContractService.getContracts(sandboxId)
        );
    }

    // Get enabled contracts
    @GetMapping("/enabled")
    public ResponseEntity<List<ApiContract>> getEnabledContracts(
            @PathVariable Long sandboxId) {

        return ResponseEntity.ok(
                apiContractService.getEnabledContracts(sandboxId)
        );
    }

    // Get a specific contract
    @GetMapping("/{contractId}")
    public ResponseEntity<ApiContract> getContract(
            @PathVariable Long sandboxId,
            @PathVariable Long contractId) {

        return ResponseEntity.ok(
                apiContractService.getContract(sandboxId, contractId)
        );
    }

    // Update a contract
    @PutMapping("/{contractId}")
    public ResponseEntity<ApiContract> updateContract(
            @PathVariable Long sandboxId,
            @PathVariable Long contractId,
            @RequestBody ApiContract contract) {

        return ResponseEntity.ok(
                apiContractService.updateContract(
                        sandboxId,
                        contractId,
                        contract
                )
        );
    }

    // Enable or disable a contract
    @PatchMapping("/{contractId}/status")
    public ResponseEntity<ApiContract> updateContractStatus(
            @PathVariable Long sandboxId,
            @PathVariable Long contractId,
            @RequestParam boolean enabled) {

        return ResponseEntity.ok(
                apiContractService.updateContractStatus(
                        sandboxId,
                        contractId,
                        enabled
                )
        );
    }

    // Delete a contract
    @DeleteMapping("/{contractId}")
    public ResponseEntity<Void> deleteContract(
            @PathVariable Long sandboxId,
            @PathVariable Long contractId) {

        apiContractService.deleteContract(sandboxId, contractId);

        return ResponseEntity.noContent().build();
    }
}
