package com.shelfsense.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "suppliers")
public class Supplier {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String name;
    public String contactPerson;
    public String phone;
    public String email;
    public String address;
    public int leadTimeDays;

    @Column(precision = 3, scale = 2)
    public BigDecimal reliabilityScore;

    public boolean active;
    public Instant createdAt;

    protected Supplier() {}

    public Supplier(
            String name,
            String contactPerson,
            String phone,
            String email,
            String address,
            int leadTimeDays,
            BigDecimal reliabilityScore,
            boolean active,
            Instant createdAt) {
        this.name = name;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.email = email;
        this.address = address;
        this.leadTimeDays = leadTimeDays;
        this.reliabilityScore = reliabilityScore;
        this.active = active;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getContactPerson() {
        return contactPerson;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getAddress() {
        return address;
    }

    public int getLeadTimeDays() {
        return leadTimeDays;
    }

    public BigDecimal getReliabilityScore() {
        return reliabilityScore;
    }

    public boolean getActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
