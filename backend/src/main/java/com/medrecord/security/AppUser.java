package com.medrecord.security;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "app_users")
public class AppUser {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String role; // ADMIN, PROVIDER, EXTERNAL_PROVIDER, PATIENT

    @Column(nullable = false)
    private String organizationId;

    @Column(nullable = false)
    private String organizationName;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public AppUser() {}

    public AppUser(String email, String passwordHash, String fullName, String role, String organizationId, String organizationName) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.organizationId = organizationId;
        this.organizationName = organizationName;
    }

    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public String getRole() { return role; }
    public String getOrganizationId() { return organizationId; }
    public String getOrganizationName() { return organizationName; }
}
