package com.consultflow.organization.domain;

import com.consultflow.shared.domain.base.AggregateRoot;
import com.consultflow.shared.domain.valueobject.OrganizationId;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Organization aggregate root (Tenant).
 * <p>
 * Represents a tenant in the multi-tenant system.
 * Each organization is a separate tenant with isolated data.
 */
@Entity
@Table(name = "organizations", indexes = {
    @Index(name = "idx_organizations_name", columnList = "name"),
    @Index(name = "idx_organizations_status", columnList = "status"),
    @Index(name = "idx_organizations_subscription", columnList = "subscription_status")
})
public class Organization extends AggregateRoot<OrganizationId> {

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "legal_name", length = 300)
    private String legalName;

    @Column(name = "registration_number", length = 100)
    private String registrationNumber;

    @Column(name = "website", length = 500)
    private String website;

    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "phone", length = 50)
    private String phone;

    @Column(name = "address", columnDefinition = "TEXT")
    private String address;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "country", length = 2)
    private String country = "FR";

    @Column(name = "subscription_plan", nullable = false, length = 50)
    private String subscriptionPlan = "TRIAL";

    @Column(name = "subscription_status", nullable = false, length = 50)
    private String subscriptionStatus = "ACTIVE";

    @Column(name = "subscription_ends_at")
    private Instant subscriptionEndsAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "settings", columnDefinition = "jsonb")
    private Map<String, Object> settings = new java.util.HashMap<>();

    @Column(name = "status", nullable = false, length = 50)
    private String status = "ACTIVE";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected Organization() {
        super(OrganizationId.generate());
    }

    public Organization(OrganizationId id, String name, String email) {
        super(id);
        this.name = name;
        this.email = email;
        this.status = "ACTIVE";
        this.subscriptionPlan = "TRIAL";
        this.subscriptionStatus = "ACTIVE";
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public static Organization create(String name, String email) {
        return new Organization(OrganizationId.generate(), name, email);
    }

    // Getters
    public String getName() {
        return name;
    }

    public String getLegalName() {
        return legalName;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public String getWebsite() {
        return website;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getAddress() {
        return address;
    }

    public String getCity() {
        return city;
    }

    public String getCountry() {
        return country;
    }

    public String getSubscriptionPlan() {
        return subscriptionPlan;
    }

    public String getSubscriptionStatus() {
        return subscriptionStatus;
    }

    public Instant getSubscriptionEndsAt() {
        return subscriptionEndsAt;
    }

    public Map<String, Object> getSettings() {
        return settings;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    // Business methods
    public void updateDetails(String legalName, String registrationNumber, String website,
                              String phone, String address, String city, String country) {
        this.legalName = legalName;
        this.registrationNumber = registrationNumber;
        this.website = website;
        this.phone = phone;
        this.address = address;
        this.city = city;
        this.country = country;
        this.updatedAt = Instant.now();
    }

    public void updateSubscription(String plan, String status, Instant endsAt) {
        this.subscriptionPlan = plan;
        this.subscriptionStatus = status;
        this.subscriptionEndsAt = endsAt;
        this.updatedAt = Instant.now();
    }

    public void updateSettings(Map<String, Object> settings) {
        this.settings = settings;
        this.updatedAt = Instant.now();
    }

    public void setStatus(String status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public boolean isActive() {
        return "ACTIVE".equals(status) && "ACTIVE".equals(subscriptionStatus);
    }
}