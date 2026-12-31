package com.shelfsense.entity;

import com.shelfsense.enums.PaymentMethod;
import com.shelfsense.enums.SaleStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "sales")
public class Sale {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String invoiceNumber;
    public Long cashierId;
    public String customerName;
    public String customerPhone;

    @Column(precision = 12, scale = 2)
    public BigDecimal subtotal;

    @Column(precision = 12, scale = 2)
    public BigDecimal discountAmount;

    @Column(precision = 12, scale = 2)
    public BigDecimal taxAmount;

    @Column(precision = 12, scale = 2)
    public BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    public PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    public SaleStatus status;

    public Instant createdAt;

    protected Sale() {}

    public Sale(
            String invoiceNumber,
            Long cashierId,
            String customerName,
            String customerPhone,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            PaymentMethod paymentMethod,
            SaleStatus status,
            Instant createdAt) {
        this.invoiceNumber = invoiceNumber;
        this.cashierId = cashierId;
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.subtotal = subtotal;
        this.discountAmount = discountAmount;
        this.taxAmount = taxAmount;
        this.totalAmount = totalAmount;
        this.paymentMethod = paymentMethod;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public Long getCashierId() {
        return cashierId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public BigDecimal getTaxAmount() {
        return taxAmount;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public SaleStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
