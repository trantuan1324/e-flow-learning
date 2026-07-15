CREATE INDEX IF NOT EXISTS idx_categories_parent_id ON categories(parent_id);

CREATE TYPE enrollment_status AS ENUM (
    'PENDING_PAYMENT',
    'ACTIVE',
    'COMPLETED',
    'CANCELLED',
    'EXPIRED'
);

CREATE TABLE enrollments (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v7(),
    user_id         UUID NOT NULL REFERENCES users(id),
    course_id       UUID NOT NULL REFERENCES courses(id),
    status          enrollment_status NOT NULL DEFAULT 'PENDING_PAYMENT',
    price_at_enroll NUMERIC(12,2) NOT NULL,
    enrolled_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    activated_at    TIMESTAMPTZ,
    completed_at    TIMESTAMPTZ,
    cancelled_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Chặn duplicate ACTIVE/PENDING_PAYMENT ở tầng DB — service chỉ catch exception
CREATE UNIQUE INDEX uq_enrollment_active_pending
    ON enrollments (user_id, course_id)
    WHERE status IN ('ACTIVE', 'PENDING_PAYMENT');

CREATE INDEX idx_enrollments_user_id ON enrollments(user_id);
CREATE INDEX idx_enrollments_course_id ON enrollments(course_id);