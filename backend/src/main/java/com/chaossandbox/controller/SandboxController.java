package com.chaossandbox.controller;

import com.chaossandbox.entity.Sandbox;
import com.chaossandbox.service.SandboxService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sandboxes")
public class SandboxController {

    private final SandboxService sandboxService;

    public SandboxController(SandboxService sandboxService) {
        this.sandboxService = sandboxService;
    }

    // Get all sandboxes
    @GetMapping
    public ResponseEntity<List<Sandbox>> getAllSandboxes() {
        return ResponseEntity.ok(
                sandboxService.getAllSandboxes()
        );
    }

    // Get sandbox by ID
    @GetMapping("/{id}")
    public ResponseEntity<Sandbox> getSandboxById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                sandboxService.getSandboxById(id)
        );
    }

    // Create sandbox
    @PostMapping
    public ResponseEntity<Sandbox> createSandbox(
            @RequestBody Sandbox sandbox) {

        Sandbox createdSandbox =
                sandboxService.createSandbox(sandbox);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(createdSandbox);
    }

    // Update sandbox
    @PutMapping("/{id}")
    public ResponseEntity<Sandbox> updateSandbox(
            @PathVariable Long id,
            @RequestBody Sandbox sandbox) {

        return ResponseEntity.ok(
                sandboxService.updateSandbox(id, sandbox)
        );
    }

    // Delete sandbox
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSandbox(
            @PathVariable Long id) {

        sandboxService.deleteSandbox(id);

        return ResponseEntity.noContent().build();
    }
}
