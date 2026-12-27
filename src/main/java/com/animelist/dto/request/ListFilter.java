package com.animelist.dto.request;

import com.animelist.model.Order;
import lombok.Data;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Data
public class ListFilter {
    private Order.ListStatus status;
    private String q;
    private Sorting sort = Sorting.RECENT;

    @Getter
    @RequiredArgsConstructor
    public enum Sorting {
        RECENT("Недавно изменённые"),
        TITLE("По названию"),
        SCORE("По оценке"),
        LEFT("Меньше осталось серий");

        private final String label;
    }
}
