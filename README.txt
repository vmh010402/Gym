HỆ THỐNG QUẢN LÝ PHÒNG TẬP GYM / YOGA
======================================

1. Chuẩn bị cơ sở dữ liệu MySQL:
   - Mở MySQL (XAMPP / MySQL Workbench / phpMyAdmin).
   - Import hoặc chạy file: sql\gym_db.sql
   - Mặc định ứng dụng kết nối:
       URL: jdbc:mysql://localhost/gym_db?useUnicode=true&characterEncoding=UTF-8
       User: root
       Password: (rỗng)
     (Có thể sửa trong src\main\java\hello\gym\MainForm.java nếu MySQL của bạn có mật khẩu.)

2. Biên dịch và chạy bằng javac (giống guide.txt):
   cd D:\1211java\gym
   javac -encoding UTF-8 -cp "lib\*" -d out -sourcepath src\main\java src\main\java\hello\gym\App.java
   java -cp "out;lib/*" hello.gym.App

3. Hoặc chạy bằng Maven:
   cd D:\1211java\gym
   mvn compile exec:java
