-- V10: Mo rong yeu cau lien he thanh lich hen xem phong.
ALTER TABLE contact_requests DROP CONSTRAINT IF EXISTS contact_requests_status_check;
ALTER TABLE contact_requests ADD CONSTRAINT contact_requests_status_check
    CHECK (status IN (
        'PENDING',
        'CONTACTED',
        'ACCEPTED',
        'RESCHEDULED',
        'CANCELLED',
        'RESOLVED'
    ));
