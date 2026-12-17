-- V14: Cai tien FR-01, FR-02, FR-06, FR-09 den FR-13 va FR-40 den FR-44.
ALTER TABLE users ADD COLUMN failed_login_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE users ADD COLUMN locked_until TIMESTAMPTZ;
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check;
ALTER TABLE users ADD CONSTRAINT users_role_check
    CHECK (role IN ('STUDENT','LANDLORD','ADMIN','MANAGER'));

CREATE TABLE login_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id),
    email VARCHAR(255) NOT NULL,
    success BOOLEAN NOT NULL,
    reason VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

ALTER TABLE rooms ADD COLUMN room_number VARCHAR(50);
ALTER TABLE rooms ADD COLUMN listing_expires_at TIMESTAMPTZ;
ALTER TABLE rooms ADD COLUMN listing_reminded_at TIMESTAMPTZ;
ALTER TABLE rooms ADD COLUMN removed_at TIMESTAMPTZ;
ALTER TABLE rooms ADD COLUMN removal_reason TEXT;
ALTER TABLE rooms DROP CONSTRAINT IF EXISTS rooms_occupancy_status_check;
ALTER TABLE rooms ADD CONSTRAINT rooms_occupancy_status_check
    CHECK (occupancy_status IN ('AVAILABLE','RENTED','MAINTENANCE'));
ALTER TABLE rooms DROP CONSTRAINT IF EXISTS rooms_moderation_status_check;
ALTER TABLE rooms ADD CONSTRAINT rooms_moderation_status_check
    CHECK (moderation_status IN ('DRAFT','PENDING','APPROVED','REJECTED','REMOVED'));
UPDATE rooms SET listing_expires_at = now() + interval '30 days'
WHERE moderation_status = 'APPROVED' AND listing_expires_at IS NULL;
UPDATE rooms SET listing_expires_at = now() + interval '2 days'
WHERE id = (SELECT MIN(id) FROM rooms WHERE moderation_status='APPROVED' AND occupancy_status='AVAILABLE');
UPDATE rooms SET room_number = 'P' || id WHERE room_number IS NULL;
CREATE UNIQUE INDEX uq_rooms_area_room_number
    ON rooms(rental_area_id, lower(room_number))
    WHERE rental_area_id IS NOT NULL AND room_number IS NOT NULL AND deleted_at IS NULL;

ALTER TABLE rooms ADD COLUMN latitude DOUBLE PRECISION;
ALTER TABLE rooms ADD COLUMN longitude DOUBLE PRECISION;
UPDATE rooms SET latitude=16.0738 + (id % 5)*0.002, longitude=108.1499 + (id % 4)*0.002 WHERE latitude IS NULL;
ALTER TABLE rental_areas ADD COLUMN latitude DOUBLE PRECISION;
ALTER TABLE rental_areas ADD COLUMN longitude DOUBLE PRECISION;
-- Toa do tham chieu gan Dai hoc Su pham Da Nang, Hoa Khanh.
UPDATE rental_areas SET latitude = 16.0738, longitude = 108.1499
WHERE latitude IS NULL;

CREATE TABLE area_managers (
    id BIGSERIAL PRIMARY KEY,
    area_id BIGINT NOT NULL REFERENCES rental_areas(id),
    manager_id BIGINT NOT NULL REFERENCES users(id),
    landlord_id BIGINT NOT NULL REFERENCES users(id),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE(area_id, manager_id)
);

INSERT INTO users (full_name, email, password_hash, phone, role, is_active)
VALUES ('Quan Ly Demo', 'quanly@demo.local',
        '$2a$10$IDcXjubnwTPEwZKt/bjIwez3ocaO764ObvmSNYZYUectrYFB4wyiq',
        NULL, 'MANAGER', TRUE)
ON CONFLICT (email) DO UPDATE SET role='MANAGER', is_active=TRUE;

INSERT INTO area_managers (area_id, manager_id, landlord_id)
SELECT a.id, m.id, a.landlord_id
FROM rental_areas a
JOIN users landlord ON landlord.id = a.landlord_id AND landlord.email='chutro@demo.local'
JOIN users m ON m.email='quanly@demo.local'
ON CONFLICT (area_id, manager_id) DO UPDATE SET active=TRUE;

-- Gan phong demo dang thue vao khu demo de quan ly xem duoc hoa don.
UPDATE rooms r SET rental_area_id = a.id
FROM rental_areas a
JOIN users landlord ON landlord.id=a.landlord_id
WHERE r.landlord_id=landlord.id AND landlord.email='chutro@demo.local'
  AND r.title='Phòng demo đang thuê để thử hóa đơn' AND r.rental_area_id IS NULL;

CREATE TABLE reminder_logs (
    id BIGSERIAL PRIMARY KEY,
    dedupe_key VARCHAR(255) NOT NULL UNIQUE,
    reminder_type VARCHAR(80) NOT NULL,
    user_id BIGINT REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE conversations (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL REFERENCES rooms(id),
    student_id BIGINT NOT NULL REFERENCES users(id),
    landlord_id BIGINT NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE(room_id, student_id)
);
CREATE TABLE messages (
    id BIGSERIAL PRIMARY KEY,
    conversation_id BIGINT NOT NULL REFERENCES conversations(id),
    sender_id BIGINT NOT NULL REFERENCES users(id),
    body TEXT NOT NULL,
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE room_reviews (
    id BIGSERIAL PRIMARY KEY,
    tenancy_id BIGINT NOT NULL UNIQUE REFERENCES tenancies(id),
    room_id BIGINT NOT NULL REFERENCES rooms(id),
    tenant_id BIGINT NOT NULL REFERENCES users(id),
    landlord_id BIGINT NOT NULL REFERENCES users(id),
    rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE operating_expenses (
    id BIGSERIAL PRIMARY KEY,
    area_id BIGINT NOT NULL REFERENCES rental_areas(id),
    created_by BIGINT NOT NULL REFERENCES users(id),
    category VARCHAR(100) NOT NULL,
    amount NUMERIC(14,2) NOT NULL CHECK (amount > 0),
    expense_month DATE NOT NULL,
    note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE online_payment_simulations (
    id BIGSERIAL PRIMARY KEY,
    invoice_id BIGINT NOT NULL REFERENCES invoices(id),
    payer_id BIGINT NOT NULL REFERENCES users(id),
    amount NUMERIC(14,2) NOT NULL CHECK (amount > 0),
    status VARCHAR(40) NOT NULL DEFAULT 'PENDING_SIMULATION',
    provider_ref VARCHAR(80) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
