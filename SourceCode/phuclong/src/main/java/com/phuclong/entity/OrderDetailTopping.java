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
import org.hibernate.annotations.Nationalized;

/** Ánh xạ bảng OrderDetailToppings - topping của 1 dòng chi tiết (lưu tên + giá lúc đặt). */
@Entity
@Table(name = "OrderDetailToppings")
public class OrderDetailTopping {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "OrderDetailToppingId")
    private Long orderDetailToppingId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "OrderDetailId", nullable = false)
    private OrderDetail orderDetail;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ToppingId", nullable = false)
    private Topping topping;

    @Nationalized
    @Column(name = "ToppingName", nullable = false, length = 100)
    private String toppingName;

    @Column(name = "Price", nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    public OrderDetailTopping() {
    }

    public OrderDetailTopping(Topping topping) {
        this.topping = topping;
        this.toppingName = topping.getToppingName();
        this.price = topping.getPrice();
    }

    public Long getOrderDetailToppingId() {
        return orderDetailToppingId;
    }

    public void setOrderDetailToppingId(Long orderDetailToppingId) {
        this.orderDetailToppingId = orderDetailToppingId;
    }

    public OrderDetail getOrderDetail() {
        return orderDetail;
    }

    public void setOrderDetail(OrderDetail orderDetail) {
        this.orderDetail = orderDetail;
    }

    public Topping getTopping() {
        return topping;
    }

    public void setTopping(Topping topping) {
        this.topping = topping;
    }

    public String getToppingName() {
        return toppingName;
    }

    public void setToppingName(String toppingName) {
        this.toppingName = toppingName;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }
}
