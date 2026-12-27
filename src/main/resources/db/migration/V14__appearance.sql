-- How each user wants to see the site. Empty palette and dark mean the look's own colours.
ALTER TABLE users ADD COLUMN look VARCHAR(20) NOT NULL DEFAULT 'GUIDE';
ALTER TABLE users ADD COLUMN palette INTEGER;
ALTER TABLE users ADD COLUMN dark BOOLEAN;
