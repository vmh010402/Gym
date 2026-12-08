package hello.gym.manager;

import hello.gym.dao.UserDAO;
import hello.gym.model.User;
import java.sql.SQLException;

public class AuthManager {
    private final UserDAO userDAO;

    public AuthManager() {
        this(new UserDAO());
    }

    AuthManager(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public User login(String username, String password) throws SQLException {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập tên đăng nhập.");
        }
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập mật khẩu.");
        }

        User user = userDAO.findByUsernameAndPassword(username.trim(), password);
        if (user == null) {
            throw new IllegalArgumentException("Tên đăng nhập hoặc mật khẩu không chính xác.");
        }
        if (!user.isActive()) {
            throw new IllegalArgumentException("Tài khoản đã bị khóa");
        }

        SessionManager.login(user);
        return user;
    }
}
