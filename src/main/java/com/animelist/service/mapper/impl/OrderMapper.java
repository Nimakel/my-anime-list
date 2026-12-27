package com.animelist.service.mapper.impl;

import com.animelist.dto.request.OrderRequestDto;
import com.animelist.model.Order;
import com.animelist.service.AnimeService;
import com.animelist.service.mapper.MapperToModel;
import org.springframework.stereotype.Component;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@Component
public class OrderMapper implements MapperToModel<OrderRequestDto, Order> {
    private final AnimeService animeService;

    @Override
    public Order mapToModel(OrderRequestDto orderRequestDto) {
        Order order = new Order();
        order.setAnime(animeService.get(orderRequestDto.getAnimeId()));
        order.setStatus(orderRequestDto.getStatus());
        order.setEpisodesWatched(orderRequestDto.getEpisodesWatched());
        order.setNote(orderRequestDto.getNote());
        order.setNotePublic(orderRequestDto.isNotePublic());
        return order;
    }
}
