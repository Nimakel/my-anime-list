package com.animelist.dto.request;

import com.animelist.model.Order;
import lombok.Data;

@Data
public class OrderRequestDto {
    private Long animeId;
    private Order.ListStatus status;
    private int episodesWatched;
    private String note;
    private boolean notePublic;
}
