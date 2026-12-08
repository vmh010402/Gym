package hello.gym.dao;

import hello.gym.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

public class UserDAO {
    public User findByUsernameAndPassword(String username, String password) throws SQLException {
        String sql = "SELECT user_id, username, password, full_name, role, is_active, created_at "
                + "FROM users WHERE username = ? AND password = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.setString(2, password);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                Timestamp createdAt = result.getTimestamp("created_at");
                return new User(
                        result.getInt("user_id"),
                        result.getString("username"),
                        result.getString("password"),
                        result.getString("full_name"),
                        result.getString("role"),
                        result.getBoolean("is_active"),
                        createdAt == null ? null : createdAt.toLocalDateTime()
                );
            }
        }
    }
}
