package com.animelist.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import java.util.HashSet;
import java.util.Locale;

@Entity
@Getter
@Setter
@Table(name = "users")
public class User implements Illustrated {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true)
    private String login;
    private String password;
    private Long imageId;
    @Enumerated(EnumType.STRING)
    private Look look = Look.DEFAULT;
    /** Null while the user keeps the look's own palette. */
    private Integer palette;
    /** Null while the user keeps the look's own background. */
    private Boolean dark;
    @ManyToMany
    @JoinTable(name = "users_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<Role> roles = new HashSet<>();

    /** Shown when there is no photo. */
    public String getInitials() {
        return login.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    public boolean isOwner() {
        return has(Role.RoleName.OWNER);
    }

    public boolean isAdmin() {
        return has(Role.RoleName.ADMIN);
    }

    public String getRoleLabel() {
        return isOwner() ? "Главный админ" : isAdmin() ? "Админ" : "Пользователь";
    }

    private boolean has(Role.RoleName name) {
        return roles.stream().anyMatch(role -> role.getRoleName() == name);
    }

    @Override
    public String toString() {
        return "User{"
                + "id=" + id
                + ", login='" + login + '\''
                + '}';
    }
}
