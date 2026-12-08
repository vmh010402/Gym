CREATE DATABASE IF NOT EXISTS gym_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE gym_db;

-- DROP TABLE IF EXISTS checkin_logs;
-- DROP TABLE IF EXISTS subscriptions;
-- DROP TABLE IF EXISTS packages;
-- DROP TABLE IF EXISTS members;
-- DROP TABLE IF EXISTS users;

CREATE TABLE users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    role ENUM('ADMIN', 'STAFF') NOT NULL DEFAULT 'STAFF',
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE members (
    member_id INT AUTO_INCREMENT PRIMARY KEY,
    member_code VARCHAR(50) NOT NULL UNIQUE,
    full_name VARCHAR(100) NOT NULL,
    phone VARCHAR(15),
    email VARCHAR(100),
    gender VARCHAR(10),
    status ENUM('ACTIVE', 'LOCKED') NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE packages (
    package_id INT AUTO_INCREMENT PRIMARY KEY,
    package_name VARCHAR(100) NOT NULL,
    type ENUM('GYM', 'YOGA') NOT NULL DEFAULT 'GYM',
    duration_days INT NOT NULL,
    price DECIMAL(12,2) NOT NULL,
    description VARCHAR(255),
    is_active TINYINT(1) NOT NULL DEFAULT 1
);

CREATE TABLE subscriptions (
    sub_id INT AUTO_INCREMENT PRIMARY KEY,
    member_id INT NOT NULL,
    package_id INT NOT NULL,
    created_by INT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    price_paid DECIMAL(12,2) NOT NULL,
    status ENUM('ACTIVE', 'EXPIRED') NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT fk_subscriptions_member
        FOREIGN KEY (member_id) REFERENCES members(member_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_subscriptions_package
        FOREIGN KEY (package_id) REFERENCES packages(package_id),
    CONSTRAINT fk_subscriptions_user
        FOREIGN KEY (created_by) REFERENCES users(user_id)
        ON DELETE SET NULL
);

CREATE TABLE checkin_logs (
    log_id INT AUTO_INCREMENT PRIMARY KEY,
    member_id INT NOT NULL,
    checkin_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    result ENUM('SUCCESS', 'EXPIRED', 'LOCKED', 'NO_PACKAGE') NOT NULL,
    note VARCHAR(255),
    CONSTRAINT fk_checkin_logs_member
        FOREIGN KEY (member_id) REFERENCES members(member_id)
        ON DELETE CASCADE
);

INSERT INTO users (user_id, username, password, full_name, role, is_active) VALUES
(1, 'admin', 'admin123', 'Nguyen Admin', 'admin', 1),
(2, 'user', 'user123', 'Nguyen User', 'staff', 1);

INSERT INTO packages (package_id, package_name, type, duration_days, price, description, is_active) VALUES
(1, 'Gym Cơ Bản 1 Tháng', 'GYM', 30, 500000.00, 'Tập Gym không giới hạn khung giờ', 1),
(2, 'Gym Tiết Kiệm 3 Tháng', 'GYM', 90, 1350000.00, 'Tặng 1 buổi đo chỉ số InBody', 1),
(3, 'Yoga Thư Giãn 1 Tháng', 'YOGA', 30, 600000.00, 'Tham gia các lớp Yoga cơ bản và nâng cao', 1),
(4, 'Yoga 3 Tháng', 'YOGA', 90, 1600000.00, 'Kèm thảm tập và tủ đồ cá nhân', 1);

INSERT INTO members (member_id, member_code, full_name, phone, email, gender, status) VALUES
(1, 'GYM001', 'Nguyễn Văn An', '0901234567', 'an.nguyen@example.com', 'Nam', 'ACTIVE'),
(2, 'GYM002', 'Trần Thị Bình', '0912345678', 'binh.tran@example.com', 'Nữ', 'ACTIVE'),
(3, 'GYM003', 'Lê Hoàng Cường', '0923456789', 'cuong.le@example.com', 'Nam', 'ACTIVE'),
(4, 'GYM004', 'Phạm Minh Dung', '0934567890', 'dung.pham@example.com', 'Nữ', 'LOCKED'),
(5, 'GYM005', 'Hoàng Lan Anh', '0945678901', 'anh.hoang@example.com', 'Nữ', 'ACTIVE');

INSERT INTO subscriptions
    (sub_id, member_id, package_id, created_by, start_date, end_date, price_paid, status) VALUES
(1, 1, 2, 1, DATE_SUB(CURDATE(), INTERVAL 20 DAY), DATE_ADD(CURDATE(), INTERVAL 70 DAY), 1350000.00, 'ACTIVE'),
(2, 2, 3, 2, DATE_SUB(CURDATE(), INTERVAL 28 DAY), DATE_ADD(CURDATE(), INTERVAL 2 DAY), 600000.00, 'ACTIVE'),
(3, 3, 1, 2, DATE_SUB(CURDATE(), INTERVAL 40 DAY), DATE_SUB(CURDATE(), INTERVAL 10 DAY), 500000.00, 'EXPIRED'),
(4, 4, 4, 1, DATE_SUB(CURDATE(), INTERVAL 60 DAY), DATE_ADD(CURDATE(), INTERVAL 30 DAY), 1600000.00, 'ACTIVE'),
(5, 5, 4, 2, DATE_SUB(CURDATE(), INTERVAL 87 DAY), DATE_ADD(CURDATE(), INTERVAL 3 DAY), 1600000.00, 'ACTIVE');

INSERT INTO checkin_logs (member_id, checkin_time, result, note) VALUES
(1, NOW(), 'SUCCESS', 'Còn 70 ngày'),
(2, DATE_SUB(NOW(), INTERVAL 2 HOUR), 'SUCCESS', 'Sắp hết hạn (còn 2 ngày)'),
(3, DATE_SUB(NOW(), INTERVAL 1 DAY), 'EXPIRED', 'Thẻ đã hết hạn 10 ngày'),
(4, DATE_SUB(NOW(), INTERVAL 3 HOUR), 'LOCKED', 'Tài khoản hội viên đang bị khóa');
