package com.assetverification.transfer;

import com.assetverification.inventory.InventoryItem;
import com.assetverification.inventory.InventoryRepository;
import com.assetverification.user.User;
import com.assetverification.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AssetTransferService {

    private final AssetTransferRepository transferRepository;
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;

    public AssetTransferService(AssetTransferRepository transferRepository,
                                 InventoryRepository inventoryRepository,
                                 UserRepository userRepository) {
        this.transferRepository = transferRepository;
        this.inventoryRepository = inventoryRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public AssetTransferRequest createRequest(Long fromCustodianId, Long toCustodianId, List<Long> itemIds) {
        AssetTransferRequest req = new AssetTransferRequest();
        req.setFromCustodianId(fromCustodianId);
        req.setToCustodianId(toCustodianId);
        req.setItemIds(itemIds);
        req.setStatus(AssetTransferRequest.TransferStatus.PENDING);
        return transferRepository.save(req);
    }

    public List<AssetTransferRequest> getRequestsByCustodian(Long custodianId) {
        return transferRepository.findByFromCustodianIdOrToCustodianId(custodianId, custodianId);
    }

    public List<AssetTransferRequest> getAllPendingRequests() {
        return transferRepository.findByStatus(AssetTransferRequest.TransferStatus.PENDING);
    }

    public List<Map<String, Object>> getAllPendingRequestsEnriched() {
        List<AssetTransferRequest> requests = transferRepository.findByStatus(AssetTransferRequest.TransferStatus.PENDING);
        return requests.stream().map(this::enrichRequest).collect(Collectors.toList());
    }

    public List<Map<String, Object>> getRequestsByCustodianEnriched(Long custodianId) {
        List<AssetTransferRequest> requests = transferRepository.findByFromCustodianIdOrToCustodianId(custodianId, custodianId);
        return requests.stream().map(this::enrichRequest).collect(Collectors.toList());
    }

    @Transactional
    public AssetTransferRequest approveRequest(Long requestId, String remarks) {
        AssetTransferRequest req = transferRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Transfer request not found: " + requestId));

        if (req.getStatus() != AssetTransferRequest.TransferStatus.PENDING) {
            throw new RuntimeException("Request is not pending");
        }

        // Perform actual transfer
        for (Long itemId : req.getItemIds()) {
            inventoryRepository.findById(itemId).ifPresent(item -> {
                item.setCustodianId(req.getToCustodianId());
                inventoryRepository.save(item);
            });
        }

        req.setStatus(AssetTransferRequest.TransferStatus.APPROVED);
        req.setAdminRemarks(remarks);
        return transferRepository.save(req);
    }

    @Transactional
    public AssetTransferRequest declineRequest(Long requestId, String remarks) {
        AssetTransferRequest req = transferRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Transfer request not found: " + requestId));

        if (req.getStatus() != AssetTransferRequest.TransferStatus.PENDING) {
            throw new RuntimeException("Request is not pending");
        }

        req.setStatus(AssetTransferRequest.TransferStatus.DECLINED);
        req.setAdminRemarks(remarks);
        return transferRepository.save(req);
    }

    private Map<String, Object> enrichRequest(AssetTransferRequest req) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", req.getId());
        map.put("status", req.getStatus());
        map.put("adminRemarks", req.getAdminRemarks());
        map.put("createdAt", req.getCreatedAt());
        map.put("updatedAt", req.getUpdatedAt());
        map.put("itemIds", req.getItemIds());

        userRepository.findById(req.getFromCustodianId()).ifPresent(u -> {
            map.put("fromCustodianId", u.getId());
            map.put("fromCustodianName", u.getFullName());
            map.put("fromCustodianDept", u.getDepartment());
        });

        userRepository.findById(req.getToCustodianId()).ifPresent(u -> {
            map.put("toCustodianId", u.getId());
            map.put("toCustodianName", u.getFullName());
            map.put("toCustodianDept", u.getDepartment());
        });

        List<Map<String, Object>> items = req.getItemIds().stream()
                .map(itemId -> inventoryRepository.findById(itemId).map(item -> {
                    Map<String, Object> iMap = new HashMap<>();
                    iMap.put("id", item.getId());
                    iMap.put("assetName", item.getAssetName());
                    iMap.put("assetTagNumber", item.getAssetTagNumber());
                    iMap.put("assetLocation", item.getAssetLocation());
                    iMap.put("status", item.getStatus());
                    return iMap;
                }).orElse(null))
                .filter(i -> i != null)
                .collect(Collectors.toList());

        map.put("items", items);
        return map;
    }
}
