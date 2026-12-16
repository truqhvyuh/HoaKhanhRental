-- V4: Tai khoan demo dang nhap duoc va anh cho phong mau.
-- Chi dung trong moi truong phat trien, khong dung khi trien khai that.
-- Mat khau chung cua 3 tai khoan demo: Demo12345678 (luu dang bcrypt).

INSERT INTO users (full_name, email, password_hash, phone, role, is_active)
VALUES
    ('Sinh Vien Demo', 'sinhvien@demo.local',
     '$2a$10$IDcXjubnwTPEwZKt/bjIwez3ocaO764ObvmSNYZYUectrYFB4wyiq',
     NULL, 'STUDENT', TRUE),
    ('Chu Tro Demo', 'chutro@demo.local',
     '$2a$10$IDcXjubnwTPEwZKt/bjIwez3ocaO764ObvmSNYZYUectrYFB4wyiq',
     NULL, 'LANDLORD', TRUE),
    ('Admin Demo', 'admin@demo.local',
     '$2a$10$IDcXjubnwTPEwZKt/bjIwez3ocaO764ObvmSNYZYUectrYFB4wyiq',
     NULL, 'ADMIN', TRUE)
ON CONFLICT (email) DO NOTHING;

INSERT INTO landlord_profiles (user_id, contact_address, description)
SELECT id, 'Hoa Khanh, Da Nang', 'Tai khoan chu tro demo'
FROM users
WHERE email = 'chutro@demo.local'
  AND NOT EXISTS (
      SELECT 1 FROM landlord_profiles WHERE user_id = users.id
  );

-- Anh phong mau: file anh nam trong thu muc uploads/rooms cua backend.
INSERT INTO room_photos (room_id, filename)
SELECT r.id, v.filename
FROM (VALUES
    ('Phong tro mau gan Dai hoc Bach khoa', 'f6b2f6ce-f249-53e9-af73-074339678f43.jpg'),
    ('Phong tro mau gan Dai hoc Bach khoa', '81f6b8a8-26c2-5a4d-8c20-ae2a74961e21.jpg'),
    ('Phong tro mau gan Dai hoc Bach khoa', 'add82d3d-0f99-58d7-969c-bba2c534c829.jpg'),
    ('Phong tro mau gia sinh vien', 'c0126e76-ffe7-56c2-ad14-9ce8d57d6464.jpg'),
    ('Phong tro mau gia sinh vien', 'e39a6c14-75a2-565c-962c-e7bd33d90823.jpg'),
    ('Phong tro mau gia sinh vien', 'b5351491-80d3-5842-b381-bd6ecaa9d780.jpg'),
    ('Phong tro mau co gac lung', 'eb53abaf-38f9-5733-ad75-c50d2a191ebf.jpg'),
    ('Phong tro mau co gac lung', '410ea596-4cd8-58f5-b708-08ed35403ad5.jpg'),
    ('Phong tro mau co gac lung', 'fcc00b51-80e7-50fa-8c83-90091fe2d2e7.jpg'),
    ('Phong tro mau cho hai sinh vien', '95e2ba3d-0448-57f4-9251-b80c869df153.jpg'),
    ('Phong tro mau cho hai sinh vien', '4f156764-1515-5bec-bfcb-08190bd12960.jpg'),
    ('Phong tro mau cho hai sinh vien', '3a3f3cd7-d17e-5b82-8bcd-21edc93e5890.jpg'),
    ('Phong tro mau dang cho duyet', '6b3d9952-dce2-57fc-be72-76d33b861c2a.jpg'),
    ('Phong tro mau dang cho duyet', 'e2866fe8-491c-5999-9470-16c963ffa801.jpg'),
    ('Phong tro mau da cho thue', 'ec2da404-627a-5a75-8c33-d6d04783e66a.jpg'),
    ('Phong tro mau da cho thue', '7826bd68-3784-50d8-b9b2-9fd3db386617.jpg')
) AS v(title, filename)
JOIN rooms r ON r.title = v.title
ON CONFLICT (filename) DO NOTHING;
