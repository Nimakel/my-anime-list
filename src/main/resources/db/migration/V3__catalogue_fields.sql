-- Open databases give the year and season of the premiere, not the exact date.
ALTER TABLE animes DROP COLUMN released_on;
ALTER TABLE animes ADD COLUMN kind VARCHAR(20) NOT NULL
    CHECK (kind IN ('TV', 'MOVIE', 'OVA', 'ONA', 'SPECIAL'));
ALTER TABLE animes ADD COLUMN release_year INTEGER CHECK (release_year BETWEEN 1900 AND 2100);
ALTER TABLE animes ADD COLUMN release_season VARCHAR(10)
    CHECK (release_season IN ('WINTER', 'SPRING', 'SUMMER', 'FALL'));
CREATE INDEX animes_release_year_idx ON animes (release_year);
