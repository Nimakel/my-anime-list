package com.animelist.model;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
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
    /** Only administrators see a hidden record. */
    @Column(name = "is_hidden")
    private boolean hidden;

    /** Shown when there is no picture. */
    public String getInitials() {
        return Arrays.stream(getName().split("\\s+")).limit(2)
                .map(word -> word.substring(0, word.offsetByCodePoints(0, 1)).toUpperCase())
                .collect(Collectors.joining());
    }
}
