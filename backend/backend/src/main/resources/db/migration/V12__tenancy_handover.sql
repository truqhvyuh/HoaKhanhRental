ALTER TABLE tenancies
    ADD COLUMN handover_status VARCHAR(24) NOT NULL DEFAULT 'SCHEDULED'
        CHECK (handover_status IN (
            'SCHEDULED', 'READY', 'RECEIVED', 'ISSUE_REPORTED'
        )),
    ADD COLUMN handover_ready_at TIMESTAMPTZ,
    ADD COLUMN handover_confirmed_at TIMESTAMPTZ,
    ADD COLUMN handover_note TEXT;
