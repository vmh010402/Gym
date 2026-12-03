CREATE DATABASE IF NOT EXISTS gym_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE gym_db;

CREATE TABLE IF NOT EXISTS packages (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(50) NOT NULL,
    duration_days INT NOT NULL,
    price DOUBLE NOT NULL,
    description VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS members (
    id INT AUTO_INCREMENT PRIMARY KEY,
    member_code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    phone VARCHAR(20),
    email VARCHAR(100),
    package_id INT,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    CONSTRAINT fk_members_package
        FOREIGN KEY (package_id) REFERENCES packages(id)
        ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS checkins (
    id INT AUTO_INCREMENT PRIMARY KEY,
    member_id INT NOT NULL,
    checkin_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(50) NOT NULL,
    note VARCHAR(255),
    CONSTRAINT fk_checkins_member
        FOREIGN KEY (member_id) REFERENCES members(id)
        ON DELETE CASCADE
);

-- Dữ liệu mẫu cho bảng packages
INSERT INTO packages (id, name, type, duration_days, price, description) VALUES
(1, 'Gym Cơ Bản 1 Tháng', 'Gym', 30, 500000, 'Tập Gym không giới hạn khung giờ'),
(2, 'Gym Tiết Kiệm 3 Tháng', 'Gym', 90, 1350000, 'Tặng 1 buổi đo chỉ số InBody'),
(3, 'Yoga Thư Giãn 1 Tháng', 'Yoga', 30, 600000, 'Tham gia các lớp Yoga cơ bản và nâng cao'),
(4, 'Yoga 3 Tháng', 'Yoga', 90, 1600000, 'Kèm thảm tập và tủ đồ cá nhân'),
(5, 'Combo Gym + Yoga VIP 1 Năm', 'Gym + Yoga', 365, 5500000, 'Full dịch vụ Gym, Yoga, xông hơi');

-- Dữ liệu mẫu cho bảng members (đủ trạng thái: còn hạn, sắp hết hạn <= 7 ngày, đã hết hạn)
INSERT INTO members (id, member_code, name, phone, email, package_id, start_date, end_date) VALUES
(1, 'GYM001', 'Nguyễn Văn An', '0901234567', 'an.nguyen@example.com', 2, DATE_SUB(CURDATE(), INTERVAL 20 DAY), DATE_ADD(CURDATE(), INTERVAL 70 DAY)),
(2, 'GYM002', 'Trần Thị Bình', '0912345678', 'binh.tran@example.com', 3, DATE_SUB(CURDATE(), INTERVAL 25 DAY), DATE_ADD(CURDATE(), INTERVAL 5 DAY)),
(3, 'GYM003', 'Lê Hoàng Cường', '0923456789', 'cuong.le@example.com', 1, DATE_SUB(CURDATE(), INTERVAL 40 DAY), DATE_SUB(CURDATE(), INTERVAL 10 DAY)),
(4, 'GYM004', 'Phạm Minh Dung', '0934567890', 'dung.pham@example.com', 5, DATE_SUB(CURDATE(), INTERVAL 60 DAY), DATE_ADD(CURDATE(), INTERVAL 305 DAY)),
(5, 'GYM005', 'Hoàng Lan Anh', '0945678901', 'anh.hoang@example.com', 4, DATE_SUB(CURDATE(), INTERVAL 87 DAY), DATE_ADD(CURDATE(), INTERVAL 3 DAY));

-- Dữ liệu mẫu cho bảng checkins
INSERT INTO checkins (member_id, checkin_time, status, note) VALUES
(1, NOW(), 'Hợp lệ', 'Còn 70 ngày'),
(2, DATE_SUB(NOW(), INTERVAL 2 HOUR), 'Hợp lệ', 'Sắp hết hạn (còn 5 ngày)'),
(3, DATE_SUB(NOW(), INTERVAL 1 DAY), 'Từ chối (Hết hạn)', 'Thẻ đã hết hạn 10 ngày');
