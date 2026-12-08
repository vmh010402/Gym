package hello.gym.dao;

import hello.gym.model.GymPackage;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PackageDAO {
    public List<GymPackage> findAll(boolean descending) throws SQLException {
        String sql = "SELECT package_id, package_name, "
                + "CASE type WHEN 'YOGA' THEN 'Yoga' ELSE 'Gym' END AS display_type, "
                + "duration_days, price, description FROM packages ORDER BY package_id "
                + (descending ? "DESC" : "ASC");
        List<GymPackage> packages = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                packages.add(new GymPackage(result.getInt("package_id"), result.getString("package_name"),
                        result.getString("display_type"), result.getInt("duration_days"),
                        result.getDouble("price"), result.getString("description")));
            }
        }
        return packages;
    }

    public int insert(GymPackage gymPackage) throws SQLException {
        String sql = "INSERT INTO packages (package_name, type, duration_days, price, description) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, gymPackage);
            return statement.executeUpdate();
        }
    }

    public int update(GymPackage gymPackage) throws SQLException {
        String sql = "UPDATE packages SET package_name = ?, type = ?, duration_days = ?, "
                + "price = ?, description = ? WHERE package_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, gymPackage);
            statement.setInt(6, gymPackage.getId());
            return statement.executeUpdate();
        }
    }

    public int delete(int id) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM packages WHERE package_id = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate();
        }
    }

    private void bind(PreparedStatement statement, GymPackage gymPackage) throws SQLException {
        statement.setString(1, gymPackage.getName());
        statement.setString(2, "Yoga".equalsIgnoreCase(gymPackage.getType()) ? "YOGA" : "GYM");
        statement.setInt(3, gymPackage.getDurationDays());
        statement.setBigDecimal(4, java.math.BigDecimal.valueOf(gymPackage.getPrice()));
        statement.setString(5, gymPackage.getDescription());
    }
}
