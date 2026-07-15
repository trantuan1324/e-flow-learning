ALTER TABLE courses ADD CONSTRAINT chk_published_has_price
    CHECK (status != 'PUBLISHED' OR price IS NOT NULL);