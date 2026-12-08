package hello.gym.manager;

import hello.gym.model.User;

public final class SessionManager {
    private static User currentUser;

    private SessionManager() {
    }

    public static void login(User user) {
        if (user == null) {
            throw new IllegalArgumentException("Không thể tạo phiên đăng nhập cho tài khoản rỗng.");
        }
        currentUser = user;
    }

    public static void logout() {
        currentUser = null;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static boolean isAdmin() {
        return isLoggedIn() && "ADMIN".equalsIgnoreCase(currentUser.getRole());
    }
}
