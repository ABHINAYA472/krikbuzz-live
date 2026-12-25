package com.krikbuzz.auth;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(columnNames = "email"))
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 255)
    private String email;
    @Column(nullable = false)
    private String passwordHash;
    @Column(nullable = false, length = 80)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role = Role.FAN;
    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected User() {}
    public User(String email, String passwordHash, String name, Role role) {
        this.email = email.toLowerCase().trim();
        this.passwordHash = passwordHash;
        this.name = name;
        this.role = role;
    }
    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getName() { return name; }
    public Role getRole() { return role; }
    public Instant getCreatedAt() { return createdAt; }
}
