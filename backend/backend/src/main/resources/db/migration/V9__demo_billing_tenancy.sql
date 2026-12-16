-- V9: Du lieu demo de giao dien hoa don FR-28..FR-37 dung duoc ngay.
-- Tao mot phong da co nguoi thue cua chu tro demo, mot hop dong va luot
-- thue cho sinh vien demo, don gia dien nuoc va mot lan thu coc.
-- Chi la du lieu mau khi chay thu, xoa cung tai khoan demo truoc khi
-- trien khai that. Khong sua cac migration V1 den V8.

INSERT INTO rooms (
    landlord_id, title, description, address, area_name, price, area_sqm,
    max_occupants, moderation_status, occupancy_status, visibility_status)
SELECT id,
       'Phòng demo đang thuê để thử hóa đơn',
       'Phòng mẫu đã có người thuê, dùng để thử chỉ số điện nước, hóa đơn, thanh toán, cọc và quyết toán.',
       'Khu vực Hòa Khánh, Đà Nẵng', 'Hòa Khánh', 2500000, 25, 2,
       'APPROVED', 'RENTED', 'VISIBLE'
FROM users
WHERE email = 'chutro@demo.local'
  AND NOT EXISTS (
      SELECT 1 FROM rooms
      WHERE title = 'Phòng demo đang thuê để thử hóa đơn');

WITH landlord AS (SELECT id FROM users WHERE email = 'chutro@demo.local'),
     tenant AS (SELECT id FROM users WHERE email = 'sinhvien@demo.local'),
     room AS (
         SELECT rooms.id FROM rooms, landlord
         WHERE rooms.landlord_id = landlord.id
           AND rooms.title = 'Phòng demo đang thuê để thử hóa đơn'
         ORDER BY rooms.id LIMIT 1),
     contract AS (
         INSERT INTO contracts (
             room_id, tenant_id, monthly_rent, deposit_amount,
             signed_date, start_date, end_date, status)
         SELECT room.id, tenant.id, 2500000, 3000000,
                DATE '2026-09-25', DATE '2026-10-01', DATE '2027-09-30',
                'ACTIVE'
         FROM room, tenant
         WHERE NOT EXISTS (
             SELECT 1 FROM contracts c
             WHERE c.room_id = room.id AND c.tenant_id = tenant.id)
         RETURNING id, room_id, tenant_id)
INSERT INTO tenancies (
    contract_id, room_id, tenant_id, move_in_date,
    initial_electric_reading, initial_water_reading, water_mode,
    occupant_count, status)
SELECT id, room_id, tenant_id, DATE '2026-10-01', 100, 10, 'METERED', 2,
       'ACTIVE'
FROM contract;

INSERT INTO service_prices (
    landlord_id, code, name, unit, unit_price, mandatory, effective_from)
SELECT landlord.id, v.code, v.name, v.unit, v.price, TRUE, DATE '2026-01-01'
FROM (SELECT id FROM users WHERE email = 'chutro@demo.local') landlord,
     (VALUES ('ELECTRIC', 'Tiền điện', 'KWH', 3500),
             ('WATER_METER', 'Tiền nước', 'M3', 15000),
             ('WATER_PER_PERSON', 'Nước khoán', 'PERSON', 80000),
             ('GARBAGE', 'Phí rác', 'MONTH', 30000))
         AS v(code, name, unit, price)
WHERE NOT EXISTS (
    SELECT 1 FROM service_prices sp
    WHERE sp.landlord_id = landlord.id AND sp.code = v.code
      AND sp.effective_from = DATE '2026-01-01');

INSERT INTO deposit_transactions (
    contract_id, tx_type, effect, amount, reference_no, note, created_by)
SELECT c.id, 'RECEIPT', 'CREDIT', 3000000, 'DEMO-COC-001',
       'Thu tiền cọc khi ký hợp đồng demo', landlord.id
FROM contracts c
JOIN rooms r ON r.id = c.room_id
JOIN users landlord ON landlord.id = r.landlord_id
JOIN users tenant ON tenant.id = c.tenant_id
WHERE landlord.email = 'chutro@demo.local'
  AND tenant.email = 'sinhvien@demo.local'
  AND r.title = 'Phòng demo đang thuê để thử hóa đơn'
  AND NOT EXISTS (
      SELECT 1 FROM deposit_transactions d
      WHERE d.contract_id = c.id AND d.reference_no = 'DEMO-COC-001');
