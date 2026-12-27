package com.animelist.dto.response;

import com.animelist.model.Order;
import java.time.Instant;
import lombok.Data;

@Data
public class OrderResponseDto {
    private Long id;
    private Long animeId;
    private Order.ListStatus status;
    private int episodesWatched;
    private String note;
    private boolean notePublic;
    private Instant changesDate;
}
