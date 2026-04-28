package com.assetverification.inventory;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "inventory_items")
public class InventoryItem {

    public enum ItemStatus {
        NOT_VERIFIED, AVAILABLE, COULDNT_LOCATE, OBSOLETE_UNSERVICEABLE, RELOCATED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "serial_number")
    private Integer serialNumber;
    @Column(name = "asset_tag_number", nullable = false)
    private String assetTagNumber;
    @Column(name = "asset_name", nullable = false)
    private String assetName;
    @Column(name = "total_qty")
    private Integer totalQty;
    @Column(name = "supplier_name")
    private String supplierName;
    private String department;
    @Column(name = "funds_from")
    private String fundsFrom;
    @Column(name = "indentor_name")
    private String indentorName;
    @Column(name = "po_number")
    private String poNumber;
    @Column(name = "asset_location")
    private String assetLocation;
    @Column(name = "warranty_details")
    private String warrantyDetails;
    @Column(name = "present_location")
    private String presentLocation;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ItemStatus status = ItemStatus.NOT_VERIFIED;
    @Column(name = "verification_remarks")
    private String verificationRemarks;
    private String comments;
    @Column(name = "custodian_id")
    private Long custodianId;
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public InventoryItem() {
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(Integer serialNumber) {
        this.serialNumber = serialNumber;
    }

    public String getAssetTagNumber() {
        return assetTagNumber;
    }

    public void setAssetTagNumber(String assetTagNumber) {
        this.assetTagNumber = assetTagNumber;
    }

    public String getAssetName() {
        return assetName;
    }

    public void setAssetName(String assetName) {
        this.assetName = assetName;
    }

    public Integer getTotalQty() {
        return totalQty;
    }

    public void setTotalQty(Integer totalQty) {
        this.totalQty = totalQty;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getFundsFrom() {
        return fundsFrom;
    }

    public void setFundsFrom(String fundsFrom) {
        this.fundsFrom = fundsFrom;
    }

    public String getIndentorName() {
        return indentorName;
    }

    public void setIndentorName(String indentorName) {
        this.indentorName = indentorName;
    }

    public String getPoNumber() {
        return poNumber;
    }

    public void setPoNumber(String poNumber) {
        this.poNumber = poNumber;
    }

    public String getAssetLocation() {
        return assetLocation;
    }

    public void setAssetLocation(String assetLocation) {
        this.assetLocation = assetLocation;
    }

    public String getWarrantyDetails() {
        return warrantyDetails;
    }

    public void setWarrantyDetails(String warrantyDetails) {
        this.warrantyDetails = warrantyDetails;
    }

    public String getPresentLocation() {
        return presentLocation;
    }

    public void setPresentLocation(String presentLocation) {
        this.presentLocation = presentLocation;
    }

    public ItemStatus getStatus() {
        return status;
    }

    public void setStatus(ItemStatus status) {
        this.status = status;
    }

    public String getVerificationRemarks() {
        return verificationRemarks;
    }

    public void setVerificationRemarks(String verificationRemarks) {
        this.verificationRemarks = verificationRemarks;
    }

    public String getComments() {
        return comments;
    }

    public void setComments(String comments) {
        this.comments = comments;
    }

    public Long getCustodianId() {
        return custodianId;
    }

    public void setCustodianId(Long custodianId) {
        this.custodianId = custodianId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public static InventoryItemBuilder builder() {
        return new InventoryItemBuilder();
    }

    public static class InventoryItemBuilder {
        private final InventoryItem i = new InventoryItem();

        public InventoryItemBuilder serialNumber(Integer v) {
            i.serialNumber = v;
            return this;
        }

        public InventoryItemBuilder assetTagNumber(String v) {
            i.assetTagNumber = v;
            return this;
        }

        public InventoryItemBuilder assetName(String v) {
            i.assetName = v;
            return this;
        }

        public InventoryItemBuilder totalQty(Integer v) {
            i.totalQty = v;
            return this;
        }

        public InventoryItemBuilder supplierName(String v) {
            i.supplierName = v;
            return this;
        }

        public InventoryItemBuilder department(String v) {
            i.department = v;
            return this;
        }

        public InventoryItemBuilder fundsFrom(String v) {
            i.fundsFrom = v;
            return this;
        }

        public InventoryItemBuilder indentorName(String v) {
            i.indentorName = v;
            return this;
        }

        public InventoryItemBuilder poNumber(String v) {
            i.poNumber = v;
            return this;
        }

        public InventoryItemBuilder assetLocation(String v) {
            i.assetLocation = v;
            return this;
        }

        public InventoryItemBuilder warrantyDetails(String v) {
            i.warrantyDetails = v;
            return this;
        }

        public InventoryItemBuilder presentLocation(String v) {
            i.presentLocation = v;
            return this;
        }

        public InventoryItemBuilder status(ItemStatus v) {
            i.status = v;
            return this;
        }

        public InventoryItemBuilder verificationRemarks(String v) {
            i.verificationRemarks = v;
            return this;
        }

        public InventoryItemBuilder comments(String v) {
            i.comments = v;
            return this;
        }

        public InventoryItemBuilder custodianId(Long v) {
            i.custodianId = v;
            return this;
        }

        public InventoryItem build() {
            return i;
        }
    }
}
