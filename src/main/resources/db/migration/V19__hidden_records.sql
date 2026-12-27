-- A hidden record keeps all its data and can be returned, but only administrators see it.
ALTER TABLE animes ADD COLUMN is_hidden BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE authors ADD COLUMN is_hidden BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE heroes ADD COLUMN is_hidden BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE studios ADD COLUMN is_hidden BOOLEAN NOT NULL DEFAULT FALSE;
