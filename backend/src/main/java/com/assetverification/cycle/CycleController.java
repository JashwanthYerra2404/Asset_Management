package com.assetverification.cycle;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cycles")
public class CycleController {

    private final CycleService cycleService;

    public CycleController(CycleService cycleService) {
        this.cycleService = cycleService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','COORDINATOR','HOD')")
    public ResponseEntity<List<VerificationCycle>> getAllCycles() {
        return ResponseEntity.ok(cycleService.getAllCycles());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','COORDINATOR','VERIFIER','CUSTODIAN','HOD')")
    public ResponseEntity<VerificationCycle> getCycleById(@PathVariable Long id) {
        return ResponseEntity.ok(cycleService.getCycleById(id));
    }

    @GetMapping("/department/{department}")
    @PreAuthorize("hasAnyRole('ADMIN','COORDINATOR','HOD')")
    public ResponseEntity<List<VerificationCycle>> getByDepartment(@PathVariable String department) {
        return ResponseEntity.ok(cycleService.getCyclesByDepartment(department));
    }

    @PostMapping
    @PreAuthorize("hasRole('COORDINATOR')")
    public ResponseEntity<VerificationCycle> createCycle(@RequestBody VerificationCycle cycle) {
        return ResponseEntity.ok(cycleService.createCycle(cycle));
    }

    @PutMapping("/{id}/assign-and-start")
    @PreAuthorize("hasRole('COORDINATOR')")
    public ResponseEntity<VerificationCycle> assignTasksAndStart(@PathVariable Long id,
            @RequestBody Map<String, Long> request) {
        return ResponseEntity.ok(cycleService.assignTasksAndStart(id, request.get("verifierId")));
    }

    @PutMapping("/{id}/start")
    @PreAuthorize("hasRole('COORDINATOR')")
    public ResponseEntity<VerificationCycle> startCycle(@PathVariable Long id) {
        return ResponseEntity.ok(cycleService.startCycle(id));
    }

    @PutMapping("/{id}/submit-to-hod")
    @PreAuthorize("hasRole('COORDINATOR')")
    public ResponseEntity<VerificationCycle> submitToHod(@PathVariable Long id) {
        return ResponseEntity.ok(cycleService.submitToHod(id));
    }

    @PutMapping("/{id}/verifier-submit")
    @PreAuthorize("hasRole('VERIFIER')")
    public ResponseEntity<VerificationCycle> submitByVerifier(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        return ResponseEntity.ok(cycleService.submitByVerifier(id, payload.get("signature")));
    }

    @PutMapping("/{id}/complete")
    @PreAuthorize("hasRole('HOD')")
    public ResponseEntity<?> completeCycle(@PathVariable Long id, @RequestBody(required = false) Map<String, String> payload) {
        try {
            String signature = payload != null ? payload.get("signature") : null;
            return ResponseEntity.ok(cycleService.completeCycle(id, signature));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage() != null ? e.getMessage() : "Unknown error"));
        }
    }

    @PutMapping("/{id}/recheck")
    @PreAuthorize("hasRole('HOD')")
    public ResponseEntity<VerificationCycle> sendForRecheck(@PathVariable Long id) {
        return ResponseEntity.ok(cycleService.sendForRecheck(id));
    }

    @PutMapping("/{id}/finalize")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<VerificationCycle> finalizeCycle(@PathVariable Long id) {
        return ResponseEntity.ok(cycleService.finalizeCycle(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('COORDINATOR')")
    public ResponseEntity<?> deleteCycle(@PathVariable Long id) {
        cycleService.deleteCycle(id);
        return ResponseEntity.ok(Map.of("message", "Cycle deleted"));
    }
}
