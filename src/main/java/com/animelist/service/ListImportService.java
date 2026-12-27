package com.animelist.service;

import com.animelist.dto.response.ImportReport;

/** Copies a list from Shikimori or MyAnimeList to the personal list. */
public interface ListImportService {
    /**
     * Titles that can't be added are told about in the report and don't stop the others.
     *
     * @param update whether titles that are already in the personal list change too
     * @throws com.animelist.exception.ListFileException when the file is not a list
     */
    ImportReport importList(String login, byte[] file, boolean update);
}
