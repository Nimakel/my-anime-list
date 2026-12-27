package com.animelist.lib;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

/** One page of a list that is already in memory. Pages are numbered from 1. */
public final class ListPage {
    private static final int SIZE = 36;

    private ListPage() {
    }

    public static <T> Page<T> of(List<T> all, int page) {
        PageRequest request = PageRequest.of(Math.max(page, 1) - 1, SIZE);
        int from = (int) Math.min(request.getOffset(), all.size());
        return new PageImpl<>(all.subList(from, Math.min(from + SIZE, all.size())),
                request, all.size());
    }
}
