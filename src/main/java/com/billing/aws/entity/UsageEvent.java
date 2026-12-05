package com.billing.aws.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "usage_events")
public class UsageEvent {

    @Id
    @Column(name = "event_id", length = 128)
    private String eventId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @Column(name = "service_code", nullable = false, length = 128)
    private String serviceCode;

    @Column(name = "sku", nullable = false, length = 128)
    private String sku;

    @Column(name = "operation", nullable = false, length = 128)
    private String operation;

    @Column(name = "usage_type", nullable = false, length = 255)
    private String usageType;

    @Column(name = "unit", nullable = false, length = 64)
    private String unit;

    @Column(name = "usage_amount", nullable = false)
    private long usageAmount;

    @Column(name = "`timestamp`", nullable = false)
    private long timestamp;

    @Column(name = "rate_applied", nullable = false, precision = 38, scale = 18)
    private BigDecimal rateApplied;

    @Column(name = "cost", nullable = false, precision = 38, scale = 18)
    private BigDecimal cost;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_id")
    private Invoice invoice;

    public UsageEvent() {
    }

    public UsageEvent(String eventId, Tenant tenant, String serviceCode, String sku, String operation, String usageType, String unit, long usageAmount, long timestamp, BigDecimal rateApplied, BigDecimal cost) {
        this.eventId = eventId;
        this.tenant = tenant;
        this.serviceCode = serviceCode;
        this.sku = sku;
        this.operation = operation;
        this.usageType = usageType;
        this.unit = unit;
        this.usageAmount = usageAmount;
        this.timestamp = timestamp;
        this.rateApplied = rateApplied;
        this.cost = cost;
    }

    public String getEventId() {
        return eventId;
    }

    public Tenant getTenant() {
        return tenant;
    }

    public void setTenant(Tenant tenant) {
        this.tenant = tenant;
    }

    public String getServiceCode() {
        return serviceCode;
    }

    public void setServiceCode(String serviceCode) {
        this.serviceCode = serviceCode;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }

    public String getUsageType() {
        return usageType;
    }

    public void setUsageType(String usageType) {
        this.usageType = usageType;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public long getUsageAmount() {
        return usageAmount;
    }

    public void setUsageAmount(long usageAmount) {
        this.usageAmount = usageAmount;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public BigDecimal getRateApplied() {
        return rateApplied;
    }

    public void setRateApplied(BigDecimal rateApplied) {
        this.rateApplied = rateApplied;
    }

    public BigDecimal getCost() {
        return cost;
    }

    public void setCost(BigDecimal cost) {
        this.cost = cost;
    }

    public Invoice getInvoice() {
        return invoice;
    }

    public void setInvoice(Invoice invoice) {
        this.invoice = invoice;
    }
}
