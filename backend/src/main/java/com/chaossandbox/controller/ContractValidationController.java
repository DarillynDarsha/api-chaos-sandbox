package com.chaossandbox.controller;

import com.chaossandbox.service.ContractValidationService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/sandboxes/{sandboxId}/contracts")
public class ContractValidationController {

    private final ContractValidationService validationService;

    public ContractValidationController(
            ContractValidationService validationService) {

        this.validationService = validationService;
    }

    // Validate individual contract
    @PostMapping("/{contractId}/validate")
    public ResponseEntity<Map<String, Object>> validateContract(
            @PathVariable Long sandboxId,
            @PathVariable Long contractId) {

        Map<String, Object> result =
                validationService.validateContract(
                        sandboxId,
                        contractId
                );

        return ResponseEntity.ok(result);
    }

    // Run all enabled contracts
    @PostMapping("/validate-all")
    public ResponseEntity<Map<String, Object>> validateAllContracts(
            @PathVariable Long sandboxId) {

        Map<String, Object> result =
                validationService.validateAllContracts(sandboxId);

        return ResponseEntity.ok(result);
    }
}
