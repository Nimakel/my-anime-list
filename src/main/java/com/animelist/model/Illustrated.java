package com.animelist.model;

/**
 * Something with a picture of its own.
 */
public interface Illustrated {
    Long getId();

    Long getImageId();

    void setImageId(Long imageId);
}
