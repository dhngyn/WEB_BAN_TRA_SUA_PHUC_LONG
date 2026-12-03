package com.phuclong.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.Nationalized;

/**
 * Ánh xạ bảng OrderDetails - từng món trong đơn.
 * UnitPrice = BasePrice + SizeExtraPrice + ToppingPrice (giá 1 ly lúc đặt).
 * LineTotal là cột tính toán trong SQL Server (Quantity * UnitPrice) nên chỉ đọc.
 */
@Entity
@Table(name = "OrderDetails")
public class OrderDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "OrderDetailId")
    private Long orderDetailId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "OrderId", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ProductId", nullable = false)
    private Product product;

    @Column(name = "Quantity", nullable = false)
    private Integer quantity;

    @Column(name = "BasePrice", nullable = false, precision = 12, scale = 2)
    private BigDecimal basePrice = BigDecimal.ZERO;

    /** Mã size lúc đặt (dùng tra công thức pha chế khi trừ kho). */
    @Column(name = "SizeId")
    private Integer sizeId;

    @Nationalized
    @Column(name = "SizeName", length = 20)
    private String sizeName;

    @Column(name = "SizeExtraPrice", nullable = false, precision = 12, scale = 2)
    private BigDecimal sizeExtraPrice = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "IceLevel", length = 20)
    private IceLevel iceLevel;

    @Column(name = "SugarLevel")
    private Integer sugarLevel;

    @Column(name = "ToppingPrice", nullable = false, precision = 12, scale = 2)
    private BigDecimal toppingPrice = BigDecimal.ZERO;

    @Column(name = "UnitPrice", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    /** Cột tính toán PERSISTED - Hibernate đọc lại sau khi INSERT. */
    @Generated
    @Column(name = "LineTotal", insertable = false, updatable = false, precision = 23, scale = 2)
    private BigDecimal lineTotal;

    @OneToMany(mappedBy = "orderDetail", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<OrderDetailTopping> toppings = new ArrayList<>();

    /** Thêm topping và gắn quan hệ 2 chiều. */
    public void addTopping(OrderDetailTopping topping) {
        topping.setOrderDetail(this);
        this.toppings.add(topping);
    }

    /** Thành tiền của dòng; nếu DB chưa trả về LineTotal thì tự tính Quantity * UnitPrice. */
    public BigDecimal computeLineTotal() {
        if (lineTotal != null) {
            return lineTotal;
        }
        if (unitPrice == null || quantity == null) {
            return BigDecimal.ZERO;
        }
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public Long getOrderDetailId() {
        return orderDetailId;
    }

    public void setOrderDetailId(Long orderDetailId) {
        this.orderDetailId = orderDetailId;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }

    public String getSizeName() {
        return sizeName;
    }

    public void setSizeName(String sizeName) {
        this.sizeName = sizeName;
    }

    public Integer getSizeId() {
        return sizeId;
    }

    public void setSizeId(Integer sizeId) {
        this.sizeId = sizeId;
    }

    public BigDecimal getSizeExtraPrice() {
        return sizeExtraPrice;
    }

    public void setSizeExtraPrice(BigDecimal sizeExtraPrice) {
        this.sizeExtraPrice = sizeExtraPrice;
    }

    public IceLevel getIceLevel() {
        return iceLevel;
    }

    public void setIceLevel(IceLevel iceLevel) {
        this.iceLevel = iceLevel;
    }

    public Integer getSugarLevel() {
        return sugarLevel;
    }

    public void setSugarLevel(Integer sugarLevel) {
        this.sugarLevel = sugarLevel;
    }

    public BigDecimal getToppingPrice() {
        return toppingPrice;
    }

    public void setToppingPrice(BigDecimal toppingPrice) {
        this.toppingPrice = toppingPrice;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }

    public List<OrderDetailTopping> getToppings() {
        return toppings;
    }

    public void setToppings(List<OrderDetailTopping> toppings) {
        this.toppings = toppings;
    }
}
