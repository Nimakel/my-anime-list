-- Chosen by an administrator. When empty, the site takes the job the person has done most often.
ALTER TABLE authors ADD COLUMN main_job VARCHAR(30) CHECK (main_job IN
    ('ORIGINAL_CREATOR', 'DIRECTOR', 'SCREENWRITER', 'STORYBOARD_ARTIST', 'CHARACTER_DESIGNER', 'COMPOSER'));
