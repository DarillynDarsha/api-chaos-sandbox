package com.chaossandbox.service;

import com.chaossandbox.entity.ApiContract;
import com.chaossandbox.entity.Sandbox;
import com.chaossandbox.repository.ApiContractRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

@Service
@Transactional
public class ApiContractService {

    private final ApiContractRepository contractRepository;
    private final SandboxService sandboxService;
    private final ObjectMapper objectMapper;

    private static final Set<String> ALLOWED_METHODS = Set.of(
            "GET", "POST", "PUT", "PATCH", "DELETE"
    );

    public ApiContractService(
            ApiContractRepository contractRepository,
            SandboxService sandboxService,
            ObjectMapper objectMapper) {

        this.contractRepository = contractRepository;
        this.sandboxService = sandboxService;
        this.objectMapper = objectMapper;
    }

    // Create a new API contract
    public ApiContract createContract(
            Long sandboxId,
            ApiContract contract) {

        Sandbox sandbox = getSandbox(sandboxId);

        validateContract(contract);

        if (contractRepository.existsBySandboxIdAndNameIgnoreCase(
                sandboxId, contract.getName().trim())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A contract with this name already exists"
            );
        }

        contract.setSandbox(sandbox);
        contract.setName(contract.getName().trim());
        contract.setMethod(contract.getMethod().toUpperCase().trim());
        contract.setEndpointPath(contract.getEndpointPath().trim());
        contract.setEnabled(true);

        return contractRepository.save(contract);
    }

    // Get all contracts for an owned sandbox
    @Transactional(readOnly = true)
    public List<ApiContract> getContracts(Long sandboxId) {

        getSandbox(sandboxId);

        return contractRepository.findBySandboxId(sandboxId);
    }

    // Get enabled contracts
    @Transactional(readOnly = true)
    public List<ApiContract> getEnabledContracts(Long sandboxId) {

        getSandbox(sandboxId);

        return contractRepository
                .findBySandboxIdAndEnabledTrue(sandboxId);
    }

    // Get a specific contract
    @Transactional(readOnly = true)
    public ApiContract getContract(
            Long sandboxId,
            Long contractId) {

        // Verify sandbox ownership before accessing its contracts.
        getSandbox(sandboxId);

        return contractRepository
                .findByIdAndSandboxId(contractId, sandboxId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "API contract not found"
                ));
    }

    // Update an existing contract
    public ApiContract updateContract(
            Long sandboxId,
            Long contractId,
            ApiContract updatedContract) {

        ApiContract existing = getContract(sandboxId, contractId);

        validateContract(updatedContract);

        String updatedName = updatedContract.getName().trim();

        if (!existing.getName().equalsIgnoreCase(updatedName)
                && contractRepository.existsBySandboxIdAndNameIgnoreCase(
                        sandboxId, updatedName)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A contract with this name already exists"
            );
        }

        existing.setName(updatedName);
        existing.setMethod(
                updatedContract.getMethod().toUpperCase().trim()
        );
        existing.setEndpointPath(
                updatedContract.getEndpointPath().trim()
        );
        existing.setExpectedStatus(
                updatedContract.getExpectedStatus()
        );
        existing.setSchemaJson(
                updatedContract.getSchemaJson()
        );
        existing.setEnabled(updatedContract.isEnabled());

        return contractRepository.save(existing);
    }

    // Delete a contract
    public void deleteContract(
            Long sandboxId,
            Long contractId) {

        ApiContract contract = getContract(sandboxId, contractId);

        contractRepository.delete(contract);
    }

    // Enable or disable a contract
    public ApiContract updateContractStatus(
            Long sandboxId,
            Long contractId,
            boolean enabled) {

        ApiContract contract = getContract(sandboxId, contractId);

        contract.setEnabled(enabled);

        return contractRepository.save(contract);
    }

    // Validate contract details
    private void validateContract(ApiContract contract) {

        if (contract == null) {
            throw new IllegalArgumentException(
                    "Contract details are required"
            );
        }

        if (contract.getName() == null
                || contract.getName().isBlank()
                || contract.getName().length() > 100) {

            throw new IllegalArgumentException(
                    "Contract name must contain 1 to 100 characters"
            );
        }

        if (contract.getMethod() == null
                || !ALLOWED_METHODS.contains(
                        contract.getMethod().trim().toUpperCase())) {

            throw new IllegalArgumentException(
                    "Unsupported HTTP method"
            );
        }

        validateEndpointPath(contract.getEndpointPath());

        if (contract.getExpectedStatus() == null
                || contract.getExpectedStatus() < 100
                || contract.getExpectedStatus() > 599) {

            throw new IllegalArgumentException(
                    "Expected status must be between 100 and 599"
            );
        }

        validateSchemaJson(contract.getSchemaJson());
    }

    // Validate endpoint path
    private void validateEndpointPath(String path) {

        if (path == null
                || path.isBlank()
                || path.length() > 2048) {

            throw new IllegalArgumentException(
                    "A valid endpoint path is required"
            );
        }

        if (!path.startsWith("/")
                || path.startsWith("//")
                || path.contains("\\")
                || path.contains("#")
                || path.contains("..")
                || path.contains(" ")) {

            throw new IllegalArgumentException(
                    "Only valid relative API endpoint paths are allowed"
            );
        }
    }

    // Validate JSON schema syntax
    private void validateSchemaJson(String schemaJson) {

        if (schemaJson == null || schemaJson.isBlank()) {

            throw new IllegalArgumentException(
                    "JSON schema is required"
            );
        }

        try {

            JsonNode schema = objectMapper.readTree(schemaJson);

            if (schema == null || !schema.isObject()) {

                throw new IllegalArgumentException(
                        "JSON schema must be a valid JSON object"
                );
            }

        } catch (Exception exception) {

            throw new IllegalArgumentException(
                    "Invalid JSON schema format"
            );
        }
    }

    // Retrieve only a sandbox owned by the authenticated user
    private Sandbox getSandbox(Long sandboxId) {

        return sandboxService.getSandboxById(sandboxId);
    }
}
