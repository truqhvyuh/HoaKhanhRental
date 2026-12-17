-- V15: Cap nhat du lieu phong mau (seed o V2) sang tieng Viet co dau,
-- dong thoi gan khu vuc cu the de loc khu vuc co ket qua.
-- Chi cap nhat dung cac phong mau theo tieu de cu, khong dung du lieu
-- nguoi dung tu dang. Khong sua cac migration V1 den V14.

UPDATE rooms SET
    title = 'Phòng trọ mẫu gần Đại học Bách khoa',
    description = 'Phòng thoáng mát, có chỗ để xe. Dữ liệu giả lập.',
    address = 'Khu vực Nguyễn Lương Bằng, Hòa Khánh, Đà Nẵng',
    area_name = 'Hòa Khánh Bắc'
WHERE title = 'Phong tro mau gan Dai hoc Bach khoa';

UPDATE rooms SET
    title = 'Phòng trọ mẫu giá sinh viên',
    description = 'Phòng đơn giản, phù hợp sinh viên. Dữ liệu giả lập.',
    address = 'Khu vực Tôn Đức Thắng, Hòa Khánh, Đà Nẵng',
    area_name = 'Hòa Khánh Nam'
WHERE title = 'Phong tro mau gia sinh vien';

UPDATE rooms SET
    title = 'Phòng trọ mẫu có gác lửng',
    description = 'Phòng có gác lửng, khu bếp riêng. Dữ liệu giả lập.',
    address = 'Khu vực Âu Cơ, Hòa Khánh, Đà Nẵng',
    area_name = 'Hòa Khánh Nam'
WHERE title = 'Phong tro mau co gac lung';

UPDATE rooms SET
    title = 'Phòng trọ mẫu cho hai sinh viên',
    description = 'Phòng rộng, gần khu vực trường học. Dữ liệu giả lập.',
    address = 'Khu vực Mẹ Suốt, Hòa Khánh, Đà Nẵng',
    area_name = 'Hòa Khánh Bắc'
WHERE title = 'Phong tro mau cho hai sinh vien';

UPDATE rooms SET
    title = 'Phòng trọ mẫu đang chờ duyệt',
    description = 'Bài đăng dùng để kiểm tra trạng thái chờ duyệt.',
    address = 'Khu vực Hòa Khánh, Đà Nẵng',
    area_name = 'Hòa Khánh'
WHERE title = 'Phong tro mau dang cho duyet';

UPDATE rooms SET
    title = 'Phòng trọ mẫu đã cho thuê',
    description = 'Phòng dùng để kiểm tra trạng thái đã cho thuê.',
    address = 'Khu vực Hòa Khánh, Đà Nẵng',
    area_name = 'Hòa Khánh'
WHERE title = 'Phong tro mau da cho thue';
