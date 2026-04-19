package com.example.app.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

/**
 * Persistent application user.
 *
 * <p>Roles are stored as a simple element collection (one table, no extra entity)
 * to keep the demo compact. In production you would normalise this into a proper
 * Role/Permission schema.
 */
@Entity
@Table(name = "app_users",
       uniqueConstraints = @UniqueConstraint(name = "uc_username", columnNames = "username"))
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(nullable = false)
    private String passwordHash;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles",
                     joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "role")
    private Set<String> roles = new HashSet<>();

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected AppUser() {}

    public AppUser(String username, String passwordHash, Set<String> roles) {
        this.username     = username;
        this.passwordHash = passwordHash;
        this.roles        = new HashSet<>(roles);
    }

    // ---------- getters ----------

    public String getId()            { return id; }
    public String getUsername()      { return username; }
    public String getPasswordHash()  { return passwordHash; }
    public Set<String> getRoles()    { return roles; }
    public boolean isEnabled()       { return enabled; }
    public Instant getCreatedAt()    { return createdAt; }

    // ---------- setters needed by JPA ----------

    public void setEnabled(boolean enabled) { this.enabled = enabled; }
}
