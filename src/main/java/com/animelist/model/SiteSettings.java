package com.animelist.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Switches for the whole site. The table always has one row.
 */
@Entity
@Getter
@Setter
@Table(name = "site_settings")
public class SiteSettings {
    public static final Long ID = 1L;

    @Id
    private Long id;
    private boolean peopleNewsVisible;
}
