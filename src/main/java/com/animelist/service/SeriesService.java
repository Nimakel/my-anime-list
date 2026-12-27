package com.animelist.service;

import com.animelist.model.Series;

public interface SeriesService {
    Series add(Series series);

    Series get(Long id);

    Series update(Long id, Series series);

    void delete(Long id);
}
