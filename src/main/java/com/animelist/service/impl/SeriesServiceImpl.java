package com.animelist.service.impl;

import com.animelist.model.Series;
import com.animelist.repository.SeriesRepository;
import com.animelist.service.SeriesService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
@Transactional
public class SeriesServiceImpl implements SeriesService {
    private final SeriesRepository seriesRepository;

    @Override
    public Series add(Series series) {
        return seriesRepository.save(series);
    }

    @Override
    public Series get(Long id) {
        return seriesRepository.findById(id).orElseThrow(() ->
                new RuntimeException("Can't get Series from DB by ID: " + id));
    }

    @Override
    public Series update(Long id, Series series) {
        Series reference = seriesRepository.findById(id).orElseThrow(() ->
                new RuntimeException("Can't get Series from DB for update by ID: " + id));
        reference.setName(series.getName());
        return reference;
    }

    @Override
    public void delete(Long id) {
        seriesRepository.deleteById(id);
    }
}
