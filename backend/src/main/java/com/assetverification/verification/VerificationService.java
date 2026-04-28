package com.assetverification.verification;

import com.assetverification.inventory.InventoryItem;
import com.assetverification.inventory.InventoryItem.ItemStatus;
import com.assetverification.inventory.InventoryRepository;
import com.assetverification.storage.S3StorageService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class VerificationService {

    private final VerificationRepository verificationRepository;
    private final InventoryRepository inventoryRepository;
    private final S3StorageService storageService;

    public VerificationService(VerificationRepository verificationRepository, InventoryRepository inventoryRepository,
            S3StorageService storageService) {
        this.verificationRepository = verificationRepository;
        this.inventoryRepository = inventoryRepository;
        this.storageService = storageService;
    }

    public List<VerificationTask> getTasksByCycle(Long cycleId) {
        return verificationRepository.findByCycleId(cycleId);
    }

    public List<VerificationTask> getTasksByVerifier(Long verifierId) {
        return verificationRepository.findByVerifierId(verifierId);
    }

    public List<VerificationTask> getPendingTasksByVerifier(Long verifierId) {
        return verificationRepository.findByVerifierIdAndSubmitted(verifierId, false);
    }

    public VerificationTask getTaskById(Long id) {
        return verificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Verification task not found with id: " + id));
    }

    public VerificationTask getTaskByItemId(Long itemId) {
        return verificationRepository.findFirstByInventoryItemIdOrderByCreatedAtDesc(itemId);
    }

    public VerificationTask submitVerification(Long taskId, ItemStatus status, String remarks, String comments) {
        VerificationTask task = getTaskById(taskId);
        task.setStatus(status);
        task.setRemarks(remarks);
        task.setComments(comments);
        task.setSubmitted(true);
        task.setVerifiedAt(LocalDateTime.now());
        InventoryItem item = inventoryRepository.findById(task.getInventoryItemId()).orElse(null);
        if (item != null) {
            item.setStatus(status);
            if (remarks != null)
                item.setVerificationRemarks(remarks);
            if (comments != null)
                item.setComments(comments);
            inventoryRepository.save(item);
        }
        return verificationRepository.save(task);
    }

    @org.springframework.transaction.annotation.Transactional
    public void bulkSubmitVerification(List<Long> taskIds, ItemStatus status, String remarks, String comments) {
        List<VerificationTask> tasks = verificationRepository.findAllById(taskIds);
        List<Long> itemIds = tasks.stream().map(VerificationTask::getInventoryItemId).toList();
        List<InventoryItem> items = inventoryRepository.findAllById(itemIds);

        LocalDateTime now = LocalDateTime.now();
        for (VerificationTask task : tasks) {
            task.setStatus(status);
            task.setRemarks(remarks);
            task.setComments(comments);
            task.setSubmitted(true);
            task.setVerifiedAt(now);
        }

        for (InventoryItem item : items) {
            item.setStatus(status);
            if (remarks != null) item.setVerificationRemarks(remarks);
            if (comments != null) item.setComments(comments);
        }

        verificationRepository.saveAll(tasks);
        inventoryRepository.saveAll(items);
    }

    public VerificationTask uploadImage(Long taskId, MultipartFile file) throws Exception {
        VerificationTask task = getTaskById(taskId);
        String imageUrl = storageService.uploadImage(file);
        String existingKeys = task.getImageKeys();
        task.setImageKeys(existingKeys != null && !existingKeys.isEmpty() ? existingKeys + "," + imageUrl : imageUrl);
        return verificationRepository.save(task);
    }

    public String[] getImageUrls(Long taskId) {
        VerificationTask task = getTaskById(taskId);
        if (task.getImageKeys() == null || task.getImageKeys().isEmpty())
            return new String[0];
        return task.getImageKeys().split(",");
    }

    public VerificationTask acceptVerification(Long taskId) {
        VerificationTask t = getTaskById(taskId);
        t.setCustodianAccepted(true);
        return verificationRepository.save(t);
    }

    @org.springframework.transaction.annotation.Transactional
    public void bulkAcceptVerification(List<Long> taskIds) {
        List<VerificationTask> tasks = verificationRepository.findAllById(taskIds);
        for (VerificationTask task : tasks) {
            task.setCustodianAccepted(true);
        }
        verificationRepository.saveAll(tasks);
    }

    public List<VerificationTask> getTasksByCustodian(Long custodianId) {
        List<InventoryItem> items = inventoryRepository.findByCustodianId(custodianId);
        List<Long> itemIds = items.stream().map(InventoryItem::getId).toList();
        if (itemIds.isEmpty()) return java.util.Collections.emptyList();
        return verificationRepository.findByInventoryItemIdIn(itemIds);
    }

    public VerificationTask rejectVerification(Long taskId) {
        VerificationTask t = getTaskById(taskId);
        t.setCustodianAccepted(false);
        return verificationRepository.save(t);
    }

    public long getCompletionPercentage(Long cycleId) {
        long total = verificationRepository.countByCycleId(cycleId);
        if (total == 0)
            return 0;
        return (verificationRepository.countByCycleIdAndSubmitted(cycleId, true) * 100) / total;
    }
}
