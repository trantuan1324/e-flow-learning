ALTER TABLE enrollments ADD CONSTRAINT price_at_enroll_positive CHECK (price_at_enroll >= 0);
