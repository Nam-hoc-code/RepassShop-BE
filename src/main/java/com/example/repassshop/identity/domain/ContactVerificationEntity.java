package com.example.repassshop.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "identity_contact_verifications")
public class ContactVerificationEntity {
    @Id
    private String id;
    @Column(nullable = false)
    private String userId;
    @Column(nullable = false, length = 30)
    private String contactType;
    @Column(nullable = false, length = 320)
    private String contactValue;
    @Column(nullable = false, length = 128)
    private String codeHash;
    @Column(nullable = false)
    private Instant expiresAt;
    private Instant verifiedAt;

    protected ContactVerificationEntity() { }

    public ContactVerificationEntity(String id, String userId, String contactType, String contactValue, String codeHash, Instant expiresAt) {
        this.id = id;
        this.userId = userId;
        this.contactType = contactType;
        this.contactValue = contactValue;
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
    }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getContactType() { return contactType; }
    public String getContactValue() { return contactValue; }
    public String getCodeHash() { return codeHash; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public void markVerified() { this.verifiedAt = Instant.now(); }
}
