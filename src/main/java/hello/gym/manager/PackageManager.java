package hello.gym.manager;

import hello.gym.dao.PackageDAO;
import hello.gym.model.GymPackage;
import java.sql.SQLException;
import java.util.List;

public class PackageManager {
    private final PackageDAO packageDAO = new PackageDAO();

    public List<GymPackage> getPackages(boolean descending) throws SQLException {
        return packageDAO.findAll(descending);
    }

    public int save(int id, String name, String type, int durationDays, double price,
            String description) throws SQLException {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập tên gói tập!");
        }
        if (durationDays <= 0) {
            throw new IllegalArgumentException("Thời hạn (ngày) phải lớn hơn 0!");
        }
        if (price < 0 || Double.isNaN(price) || Double.isInfinite(price)) {
            throw new IllegalArgumentException("Giá tiền không được âm!");
        }
        GymPackage gymPackage = new GymPackage(id, name.trim(), type, durationDays, price, description);
        return id > 0 ? packageDAO.update(gymPackage) : packageDAO.insert(gymPackage);
    }

    public int delete(int id) throws SQLException {
        if (id <= 0) throw new IllegalArgumentException("Gói tập không hợp lệ.");
        return packageDAO.delete(id);
    }
}
