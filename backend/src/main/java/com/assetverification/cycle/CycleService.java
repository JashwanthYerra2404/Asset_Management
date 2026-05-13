package com.assetverification.cycle;

import com.assetverification.cycle.VerificationCycle.CycleStatus;
import com.assetverification.department.DepartmentConstants;
import com.assetverification.inventory.InventoryItem;
import com.assetverification.inventory.InventoryRepository;
import com.assetverification.verification.VerificationTask;
import com.assetverification.verification.VerificationRepository;
import com.assetverification.user.UserRepository;
import com.assetverification.user.UserRole;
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
    private final UserRepository userRepository;

    public CycleService(CycleRepository cycleRepository, InventoryRepository inventoryRepository,
            VerificationRepository verificationRepository, com.assetverification.dispute.DisputeService disputeService,
            com.assetverification.storage.S3StorageService storageService, UserRepository userRepository) {
        this.cycleRepository = cycleRepository;
        this.inventoryRepository = inventoryRepository;
        this.verificationRepository = verificationRepository;
        this.disputeService = disputeService;
        this.storageService = storageService;
        this.userRepository = userRepository;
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

    public boolean hasHodForDepartment(String department) {
        return !userRepository.findByRoleAndDepartment(UserRole.HOD, department).isEmpty();
    }

    public VerificationCycle createCycle(VerificationCycle cycle) {
        cycle.setStatus(CycleStatus.DRAFT);
        cycle.setDepartment(DepartmentConstants.normalize(cycle.getDepartment()));
        return cycleRepository.save(cycle);
    }

    @Transactional
    public VerificationCycle assignTasksAndStart(Long cycleId, List<Long> verifierIds) {
        if (verifierIds == null || verifierIds.isEmpty()) {
            throw new RuntimeException("At least one verifier must be selected.");
        }
        
        VerificationCycle cycle = getCycleById(cycleId);
        List<InventoryItem> allItems = inventoryRepository.findByDepartment(cycle.getDepartment());
        
        // Find items already in active cycles
        List<Long> activeItemIds = verificationRepository.findInventoryItemIdsInActiveCycles();
        
        // Filter out items already in active cycles
        List<InventoryItem> itemsToAssign = allItems.stream()
            .filter(item -> !activeItemIds.contains(item.getId()))
            .collect(java.util.stream.Collectors.toList());

        if (itemsToAssign.isEmpty()) {
            throw new RuntimeException("All assets in this department are already part of other active verification cycles.");
        }
        
        List<VerificationTask> tasksToSave = new java.util.ArrayList<>();
        for (int i = 0; i < itemsToAssign.size(); i++) {
            InventoryItem item = itemsToAssign.get(i);
            // Distribute tasks among verifiers (round-robin)
            Long verifierId = verifierIds.get(i % verifierIds.size());
            
            VerificationTask task = VerificationTask.builder()
                    .cycleId(cycleId)
                    .inventoryItemId(item.getId())
                    .verifierId(verifierId)
                    .submitted(false)
                    .build();
            tasksToSave.add(task);
        }
        
        verificationRepository.saveAll(tasksToSave);
        cycle.setTotalItems(itemsToAssign.size());
        cycle.setVerifiedItems(0);
        cycle.setStatus(CycleStatus.IN_PROGRESS);
        return cycleRepository.save(cycle);
    }

    public VerificationCycle startCycle(Long id) {
        VerificationCycle c = getCycleById(id);
        c.setStatus(CycleStatus.IN_PROGRESS);
        return cycleRepository.save(c);
    }

    public VerificationCycle submitByVerifier(Long id, Long verifierId, String signatureBase64) {
        VerificationCycle c = getCycleById(id);
        if (signatureBase64 != null && !signatureBase64.isEmpty()) {
            try {
                String url = storageService.uploadImage(signatureBase64, "verifier_sig_" + id + "_" + verifierId + "_" + System.currentTimeMillis());
                c.setVerifierSignatureUrl(url); // Keep for legacy/single-sig backward compatibility
                
                // Track which verifier signed
                String signed = c.getSignedVerifiers();
                if (signed == null) signed = "";
                java.util.Set<String> signedSet = new java.util.LinkedHashSet<>(java.util.Arrays.asList(signed.split(",")));
                signedSet.remove("");
                
                // Track signature URLs
                String urls = c.getVerifierSignatureUrls();
                if (urls == null) urls = "";
                java.util.List<String> urlList = new java.util.ArrayList<>(java.util.Arrays.asList(urls.split(",")));
                urlList.remove("");

                if (!signedSet.contains(String.valueOf(verifierId))) {
                    signedSet.add(String.valueOf(verifierId));
                    urlList.add(url);
                } else {
                    // Update existing signature URL for this verifier (if they re-sign)
                    int index = new java.util.ArrayList<>(signedSet).indexOf(String.valueOf(verifierId));
                    if (index >= 0 && index < urlList.size()) {
                        urlList.set(index, url);
                    } else {
                        // Edge case recovery: If DB was corrupted and URL list is shorter than signed list
                        urlList.add(url);
                    }
                }
                
                c.setSignedVerifiers(String.join(",", signedSet));
                c.setVerifierSignatureUrls(String.join(",", urlList));
                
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

        // Check if an HOD exists for this cycle's department
        List<com.assetverification.user.User> hodUsers = userRepository.findByRoleAndDepartment(UserRole.HOD, c.getDepartment());
        if (hodUsers.isEmpty()) {
            throw new RuntimeException("No HOD found for department '" + c.getDepartment() + "'. Please ask the Admin to create an HOD for this department before forwarding.");
        }

        c.setStatus(CycleStatus.PENDING_HOD);
        c.setVerifiedItems((int) verificationRepository.countByCycleIdAndSubmitted(id, true));
        return cycleRepository.save(c);
    }

    @Transactional
    public VerificationCycle completeCycle(Long id, String hodSignatureBase64) {
        VerificationCycle c = getCycleById(id);
        
        if (hodSignatureBase64 != null && !hodSignatureBase64.isEmpty()) {
            try {
                String url = storageService.uploadImage(hodSignatureBase64, "hod_sig_" + id + "_" + System.currentTimeMillis());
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

    @Transactional
    public VerificationCycle sendForRecheck(Long id) {
        VerificationCycle c = getCycleById(id);
        // Delete all existing verification tasks — cycle restarts from scratch
        List<VerificationTask> tasks = verificationRepository.findByCycleId(id);
        if (tasks != null && !tasks.isEmpty()) {
            verificationRepository.deleteAll(tasks);
        }
        // Reset counters and signatures
        c.setTotalItems(0);
        c.setVerifiedItems(0);
        c.setVerifierSignatureUrl(null);
        c.setSignedVerifiers("");
        c.setVerifierSignatureUrls("");
        c.setHodSignatureUrl(null);
        c.setStatus(CycleStatus.DRAFT);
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
