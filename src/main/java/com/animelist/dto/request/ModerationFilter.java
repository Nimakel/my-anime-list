package com.animelist.dto.request;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ModerationFilter {
    private Kind kind;
    private boolean hidden;
    private String q;

    public enum Kind {
        REVIEW, COMMENT
    }
}
