package com.sas.agents.triage.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class SupportRecord {
    @Id
    private String reference;
    private String status;
    @Column(length = 4000)
    private String details;

    public SupportRecord() {
    }

    public SupportRecord(String reference, String status, String details) {
        this.reference = reference;
        this.status = status;
        this.details = details;
    }

    public String getReference() { return reference; }
    public String getStatus() { return status; }
    public String getDetails() { return details; }
}
