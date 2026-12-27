package com.animelist.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/**
 * A one-time registration link. The first administrator's invitation has no creator.
 */
@Entity
@Getter
@Setter
@Table(name = "invitations")
public class Invitation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String code;
    @Enumerated(EnumType.STRING)
    private Role.RoleName role;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;
    @CreationTimestamp
    private Instant createdAt;
    private Instant expiresAt;
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "used_by")
    private User usedBy;
    private Instant usedAt;

    public boolean isExpired() {
        return usedBy == null && !expiresAt.isAfter(Instant.now());
    }
}
