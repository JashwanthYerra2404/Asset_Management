package com.assetverification.cycle;

import com.assetverification.cycle.VerificationCycle.CycleStatus;
import com.assetverification.department.DepartmentConstants;
import com.assetverification.inventory.InventoryItem;
import com.assetverification.inventory.InventoryRepository;
import com.assetverification.verification.VerificationTask;
import com.assetverification.verification.VerificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class CycleService {

    private final CycleRepository cycleRepository;
    private final InventoryRepository inventoryRepository;
    private final VerificationRepository verificationRepository;
    private final com.assetverification.dispute.DisputeService disputeService;
    private final com.assetverification.storage.S3StorageService storageService;

    public CycleService(CycleRepository cycleRepository, InventoryRepository inventoryRepository,
            VerificationRepository verificationRepository, com.assetverification.dispute.DisputeService disputeService,
            com.assetverification.storage.S3StorageService storageService) {
        this.cycleRepository = cycleRepository;
        this.inventoryRepository = inventoryRepository;
        this.verificationRepository = verificationRepository;
        this.disputeService = disputeService;
        this.storageService = storageService;
    }

    public List<VerificationCycle> getAllCycles() {
        return cycleRepository.findAll();
    }

    public VerificationCycle getCycleById(Long id) {
        return cycleRepository.findById(id).orElseThrow(() -> new RuntimeException("Cycle not found with id: " + id));
    }

    public List<VerificationCycle> getCyclesByDepartment(String department) {
        return cycleRepository.findByDepartment(department);
    }

    public List<VerificationCycle> getCyclesByStatus(CycleStatus status) {
        return cycleRepository.findByStatus(status);
    }

    public VerificationCycle createCycle(VerificationCycle cycle) {
        cycle.setStatus(CycleStatus.DRAFT);
        cycle.setDepartment(DepartmentConstants.normalize(cycle.getDepartment()));
        return cycleRepository.save(cycle);
    }

    @Transactional
    public VerificationCycle assignTasksAndStart(Long cycleId, Long verifierId) {
        VerificationCycle cycle = getCycleById(cycleId);
        List<InventoryItem> items = inventoryRepository.findByDepartment(cycle.getDepartment());
        
        List<VerificationTask> tasksToSave = new java.util.ArrayList<>();
        for (InventoryItem item : items) {
            VerificationTask task = VerificationTask.builder().cycleId(cycleId).inventoryItemId(item.getId())
                    .verifierId(verifierId).submitted(false).build();
            tasksToSave.add(task);
        }
        verificationRepository.saveAll(tasksToSave);
        cycle.setTotalItems(items.size());
        cycle.setVerifiedItems(0);
        cycle.setStatus(CycleStatus.IN_PROGRESS);
        return cycleRepository.save(cycle);
    }

    public VerificationCycle startCycle(Long id) {
        VerificationCycle c = getCycleById(id);
        c.setStatus(CycleStatus.IN_PROGRESS);
        return cycleRepository.save(c);
    }

    public VerificationCycle submitByVerifier(Long id, String signatureBase64) {
        VerificationCycle c = getCycleById(id);
        if (signatureBase64 != null && signatureBase64.contains(",")) {
            try {
                byte[] imageBytes = java.util.Base64.getDecoder().decode(signatureBase64.split(",")[1]);
                String url = storageService.uploadImage(imageBytes, "verifier_sig_" + id + "_" + System.currentTimeMillis());
                c.setVerifierSignatureUrl(url);
            } catch (Exception e) {
                throw new RuntimeException("Failed to upload verifier signature", e);
            }
        }
        return cycleRepository.save(c);
    }

    public VerificationCycle submitToHod(Long id) {
        if (disputeService.hasOpenDisputes(id)) {
            throw new RuntimeException("Cannot submit cycle: There are unresolved disputes from custodians.");
        }
        VerificationCycle c = getCycleById(id);
        c.setStatus(CycleStatus.PENDING_HOD);
        c.setVerifiedItems((int) verificationRepository.countByCycleIdAndSubmitted(id, true));
        return cycleRepository.save(c);
    }

    @Transactional
    public VerificationCycle completeCycle(Long id, String hodSignatureBase64) {
        VerificationCycle c = getCycleById(id);
        
        if (hodSignatureBase64 != null && hodSignatureBase64.contains(",")) {
            try {
                byte[] imageBytes = java.util.Base64.getDecoder().decode(hodSignatureBase64.split(",")[1]);
                String url = storageService.uploadImage(imageBytes, "hod_sig_" + id + "_" + System.currentTimeMillis());
                c.setHodSignatureUrl(url);
            } catch (Exception e) {
                throw new RuntimeException("Failed to upload HOD signature", e);
            }
        }

        c.setStatus(CycleStatus.PENDING_ADMIN);
        return cycleRepository.save(c);
    }

    @Transactional
    public VerificationCycle finalizeCycle(Long id) {
        VerificationCycle c = getCycleById(id);

        List<VerificationTask> tasks = verificationRepository.findByCycleId(id);
        if (tasks != null && !tasks.isEmpty()) {
            List<Long> itemIds = tasks.stream()
                .filter(t -> t.isSubmitted() && t.getStatus() != null)
                .map(VerificationTask::getInventoryItemId)
                .toList();
                
            if (!itemIds.isEmpty()) {
                List<InventoryItem> itemsToUpdate = inventoryRepository.findAllById(itemIds);
                java.util.Map<Long, VerificationTask> taskMap = new java.util.HashMap<>();
                for (VerificationTask t : tasks) {
                    taskMap.put(t.getInventoryItemId(), t);
                }
                
                for (InventoryItem item : itemsToUpdate) {
                    VerificationTask task = taskMap.get(item.getId());
                    if (task != null) {
                        item.setStatus(task.getStatus());
                        if (task.getRemarks() != null && !task.getRemarks().isEmpty()) {
                            item.setVerificationRemarks(task.getRemarks());
                        }
                    }
                }
                inventoryRepository.saveAll(itemsToUpdate);
            }
        }
        
        c.setEndDate(java.time.LocalDate.now());
        c.setStatus(CycleStatus.COMPLETE);
        return cycleRepository.save(c);
    }

    public VerificationCycle sendForRecheck(Long id) {
        VerificationCycle c = getCycleById(id);
        c.setStatus(CycleStatus.IN_PROGRESS);
        return cycleRepository.save(c);
    }

    @Transactional
    public void deleteCycle(Long id) {
        List<VerificationTask> tasks = verificationRepository.findByCycleId(id);
        if (tasks != null && !tasks.isEmpty()) {
            verificationRepository.deleteAll(tasks);
        }
        cycleRepository.deleteById(id);
    }
}
