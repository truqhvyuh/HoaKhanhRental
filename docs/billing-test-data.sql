-- Du lieu thu cong cho FR-28..FR-37 (KHONG phai migration, chi chay tren may dev).
-- Cach chay (da co chu tro, nguoi thue va it nhat 1 phong cua chu tro do):
--   psql -d hoakhanh_rental -v landlord_email="'chu@example.com'" \
--        -v tenant_email="'thue@example.com'" -f billing-test-data.sql
-- Ket qua: 1 hop dong (coc 3.000.000, phong 2.500.000), 1 luot thue
-- (dien dau 100, nuoc dau 10), don gia dien/nuoc/rac hieu luc tu 2026-01-01.

WITH l AS (SELECT id FROM users WHERE email = :landlord_email),
     t AS (SELECT id FROM users WHERE email = :tenant_email),
     r AS (SELECT rooms.id FROM rooms, l WHERE rooms.landlord_id = l.id
           ORDER BY rooms.id LIMIT 1),
     c AS (
        INSERT INTO contracts (room_id, tenant_id, monthly_rent, deposit_amount,
                               signed_date, start_date, end_date)
        SELECT r.id, t.id, 2500000, 3000000, DATE '2026-09-25',
               DATE '2026-10-01', DATE '2027-09-30' FROM r, t
        RETURNING id, room_id, tenant_id)
INSERT INTO tenancies (contract_id, room_id, tenant_id, move_in_date,
                       initial_electric_reading, initial_water_reading,
                       water_mode, occupant_count)
SELECT c.id, c.room_id, c.tenant_id, DATE '2026-10-01', 100, 10,
       'METERED', 2 FROM c;

INSERT INTO service_prices (landlord_id, code, name, unit, unit_price,
                            mandatory, effective_from)
SELECT l.id, v.code, v.name, v.unit, v.price, TRUE, DATE '2026-01-01'
FROM (SELECT id FROM users WHERE email = :landlord_email) l,
     (VALUES ('ELECTRIC',    'Tiền điện',    'KWH',   3500),
             ('WATER_METER', 'Tiền nước',    'M3',   15000),
             ('WATER_PER_PERSON', 'Nước khoán', 'PERSON', 80000),
             ('GARBAGE',     'Phí rác',      'MONTH', 30000)) AS v(code, name, unit, price);
