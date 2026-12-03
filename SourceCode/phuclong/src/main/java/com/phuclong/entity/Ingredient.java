package com.phuclong.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.hibernate.annotations.Nationalized;

/**
 * Ánh xạ bảng Ingredients - nguyên liệu trong kho.
 * Tồn kho (StockQuantity) chỉ được thay đổi qua InventoryService để luôn có phiếu kho đi kèm.
 */
@Entity
@Table(name = "Ingredients")
public class Ingredient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IngredientId")
    private Integer ingredientId;

    @Nationalized
    @Column(name = "IngredientName", nullable = false, length = 100)
    private String ingredientName;

    @Nationalized
    @Column(name = "Unit", nullable = false, length = 20)
    private String unit;

    @Column(name = "StockQuantity", nullable = false, precision = 12, scale = 2)
    private BigDecimal stockQuantity = BigDecimal.ZERO;

    @Column(name = "MinStock", nullable = false, precision = 12, scale = 2)
    private BigDecimal minStock = BigDecimal.ZERO;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "SupplierId")
    private Supplier supplier;

    @Column(name = "IsActive", nullable = false)
    private Boolean isActive = Boolean.TRUE;

    @Column(name = "UpdatedAt")
    private LocalDateTime updatedAt;

    /** Hết hàng: tồn = 0. */
    public boolean isOutOfStock() {
        return stockQuantity == null || stockQuantity.signum() <= 0;
    }

    /** Sắp hết: còn hàng nhưng tồn <= mức tối thiểu. */
    public boolean isLowStock() {
        return !isOutOfStock() && minStock != null && stockQuantity.compareTo(minStock) <= 0;
    }

    /** Mã trạng thái tồn kho cho giao diện: OUT / LOW / OK. */
    public String getStockLevel() {
        if (isOutOfStock()) {
            return "OUT";
        }
        return isLowStock() ? "LOW" : "OK";
    }

    public Integer getIngredientId() {
        return ingredientId;
    }

    public void setIngredientId(Integer ingredientId) {
        this.ingredientId = ingredientId;
    }

    public String getIngredientName() {
        return ingredientName;
    }

    public void setIngredientName(String ingredientName) {
        this.ingredientName = ingredientName;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public BigDecimal getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(BigDecimal stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public BigDecimal getMinStock() {
        return minStock;
    }

    public void setMinStock(BigDecimal minStock) {
        this.minStock = minStock;
    }

    public Supplier getSupplier() {
        return supplier;
    }

    public void setSupplier(Supplier supplier) {
        this.supplier = supplier;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
