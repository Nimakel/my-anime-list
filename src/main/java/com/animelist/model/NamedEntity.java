package com.animelist.model;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * A person or a studio: one record for everything they worked on.
 */
@MappedSuperclass
@Getter
@Setter
public abstract class NamedEntity implements Illustrated {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    /** Other spellings of the name. */
    private List<String> aliases = new ArrayList<>();
    private Long imageId;
}
