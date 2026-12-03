package hello.gym;

import java.awt.Color;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

/**
 * Tab Điểm danh hội viên bằng mã QR / ID.
 */
public class CheckinPanel extends javax.swing.JPanel {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private DefaultTableModel model;

    public CheckinPanel() {
        initComponents();
        model = new DefaultTableModel(
                new Object[]{"ID", "Mã QR/ID", "Họ tên", "Gói tập", "Thời gian điểm danh", "Trạng thái", "Ghi chú"},
                0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        jTableCheckins.setModel(model);
        jTableCheckins.setRowHeight(24);
    }

    public void loadData() {
        model.setRowCount(0);
        boolean todayOnly = "Hôm nay".equals(jComboBoxFilter.getSelectedItem());

        String sql = "SELECT c.id, m.member_code, m.name, COALESCE(p.name, 'Không có') AS package_name, "
                + "c.checkin_time, c.status, c.note "
                + "FROM checkins c "
                + "JOIN members m ON c.member_id = m.id "
                + "LEFT JOIN packages p ON m.package_id = p.id ";
        if (todayOnly) {
            sql += "WHERE DATE(c.checkin_time) = CURDATE() ";
        }
        sql += "ORDER BY c.checkin_time DESC, c.id DESC";

        try (Connection conn = MainForm.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Timestamp ts = rs.getTimestamp("checkin_time");
                String timeStr = ts != null ? ts.toLocalDateTime().format(TIME_FMT) : "";
                model.addRow(new Object[]{
                    rs.getInt("id"),
                    rs.getString("member_code"),
                    rs.getString("name"),
                    rs.getString("package_name"),
                    timeStr,
                    rs.getString("status"),
                    rs.getString("note")
                });
            }
        } catch (SQLException e) {
            MainForm.showDbError(this, e, true);
        }
    }

    private void performCheckin() {
        String code = jTextFieldScanCode.getText().trim();
        if (code.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập hoặc quét Mã QR / ID hội viên!");
            jTextFieldScanCode.requestFocusInWindow();
            return;
        }

        String baseSql = "SELECT m.id, m.member_code, m.name, m.end_date, "
                + "COALESCE(p.name, 'Chưa đăng ký') AS package_name "
                + "FROM members m LEFT JOIN packages p ON m.package_id = p.id ";

        try (Connection conn = MainForm.getConnection()) {
            int memberId = -1;
            String memberCode = "";
            String memberName = "";
            String packageName = "";
            LocalDate endDate = null;

            try (PreparedStatement ps = conn.prepareStatement(baseSql + "WHERE m.member_code = ?")) {
                ps.setString(1, code);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        memberId = rs.getInt("id");
                        memberCode = rs.getString("member_code");
                        memberName = rs.getString("name");
                        packageName = rs.getString("package_name");
                        endDate = rs.getDate("end_date").toLocalDate();
                    }
                }
            }

            if (memberId == -1 && code.matches("\\d+")) {
                try (PreparedStatement ps = conn.prepareStatement(baseSql + "WHERE m.id = ?")) {
                    ps.setInt(1, Integer.parseInt(code));
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            memberId = rs.getInt("id");
                            memberCode = rs.getString("member_code");
                            memberName = rs.getString("name");
                            packageName = rs.getString("package_name");
                            endDate = rs.getDate("end_date").toLocalDate();
                        }
                    }
                }
            }

            if (memberId == -1) {
                setResultBanner(
                        new Color(255, 235, 238),
                        new Color(183, 28, 28),
                        "KHÔNG TÌM THẤY HỘI VIÊN",
                        "Không có hội viên nào khớp với mã: " + code
                );
                jTextFieldScanCode.selectAll();
                jTextFieldScanCode.requestFocusInWindow();
                return;
            }

            long daysLeft = MainForm.getDaysRemaining(endDate);
            String status;
            String note;

            if (daysLeft < 0) {
                status = "Từ chối (Hết hạn)";
                note = "Thẻ đã hết hạn " + Math.abs(daysLeft) + " ngày";
                setResultBanner(
                        new Color(255, 235, 238),
                        new Color(183, 28, 28),
                        "TỪ CHỐI - THẺ ĐÃ HẾT HẠN (" + memberCode + ")",
                        "Hội viên: " + memberName + " | Gói: " + packageName
                                + " | Hết hạn ngày: " + endDate + " (" + note + ")"
                );
                insertCheckin(conn, memberId, status, note);
                loadData();
                JOptionPane.showMessageDialog(
                        this,
                        "Thẻ của hội viên " + memberName + " (" + memberCode + ") đã hết hạn!\n"
                                + "Vui lòng chuyển sang tab 'Theo dõi Hạn thẻ' để gia hạn.",
                        "Cảnh báo hết hạn thẻ",
                        JOptionPane.WARNING_MESSAGE
                );
            } else {
                status = "Hợp lệ";
                note = daysLeft <= 7
                        ? "Sắp hết hạn (còn " + daysLeft + " ngày)"
                        : "Còn " + daysLeft + " ngày";

                Color bg = daysLeft <= 7 ? new Color(255, 248, 225) : new Color(232, 245, 233);
                Color fg = daysLeft <= 7 ? new Color(230, 81, 0) : new Color(27, 94, 32);

                setResultBanner(
                        bg,
                        fg,
                        "ĐIỂM DANH THÀNH CÔNG (" + memberCode + ")",
                        "Hội viên: " + memberName + " | Gói: " + packageName
                                + " | Hạn thẻ: " + endDate + " (" + note + ")"
                );
                insertCheckin(conn, memberId, status, note);
                loadData();
            }

            jTextFieldScanCode.setText("");
            jTextFieldScanCode.requestFocusInWindow();
        } catch (SQLException e) {
            MainForm.showDbError(this, e, false);
        }
    }

    private void insertCheckin(Connection conn, int memberId, String status, String note) throws SQLException {
        String sql = "INSERT INTO checkins (member_id, status, note) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            ps.setString(2, status);
            ps.setString(3, note);
            ps.executeUpdate();
        }
    }

    private void setResultBanner(Color bg, Color fg, String title, String detail) {
        jPanelResult.setBackground(bg);
        jLabelResultStatus.setForeground(fg);
        jLabelResultStatus.setText(title);
        jLabelResultDetail.setText(detail);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabelHint = new javax.swing.JLabel();
        jTextFieldScanCode = new javax.swing.JTextField();
        jButtonCheckin = new javax.swing.JButton();
        jPanelResult = new javax.swing.JPanel();
        jLabelResultStatus = new javax.swing.JLabel();
        jLabelResultDetail = new javax.swing.JLabel();
        jLabelFilter = new javax.swing.JLabel();
        jComboBoxFilter = new javax.swing.JComboBox<>();
        jButtonReload = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        jTableCheckins = new javax.swing.JTable();

        jLabelHint.setText("Nhập hoặc quét Mã QR / ID hội viên (ví dụ: GYM001) rồi nhấn Enter hoặc bấm Điểm danh:");

        jTextFieldScanCode.setFont(new java.awt.Font("SansSerif", 1, 16)); // NOI18N
        jTextFieldScanCode.addActionListener(this::jTextFieldScanCodeActionPerformed);

        jButtonCheckin.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        jButtonCheckin.setText("Điểm danh");
        jButtonCheckin.addActionListener(this::jButtonCheckinActionPerformed);

        jPanelResult.setBackground(new java.awt.Color(245, 247, 250));
        jPanelResult.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(204, 204, 204)));

        jLabelResultStatus.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        jLabelResultStatus.setText("Sẵn sàng quét thẻ hội viên...");

        jLabelResultDetail.setText("Thông tin hội viên và hạn thẻ sẽ hiển thị tại đây.");

        javax.swing.GroupLayout jPanelResultLayout = new javax.swing.GroupLayout(jPanelResult);
        jPanelResult.setLayout(jPanelResultLayout);
        jPanelResultLayout.setHorizontalGroup(
            jPanelResultLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanelResultLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(jPanelResultLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabelResultStatus, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jLabelResultDetail, javax.swing.GroupLayout.DEFAULT_SIZE, 850, Short.MAX_VALUE))
                .addGap(12, 12, 12))
        );
        jPanelResultLayout.setVerticalGroup(
            jPanelResultLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanelResultLayout.createSequentialGroup()
                .addGap(10, 10, 10)
                .addComponent(jLabelResultStatus)
                .addGap(6, 6, 6)
                .addComponent(jLabelResultDetail)
                .addGap(10, 10, 10))
        );

        jLabelFilter.setText("Lịch sử điểm danh:");

        jComboBoxFilter.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Hôm nay", "Tất cả" }));
        jComboBoxFilter.addActionListener(this::jComboBoxFilterActionPerformed);

        jButtonReload.setText("Tải lại");
        jButtonReload.addActionListener(this::jButtonReloadActionPerformed);

        jTableCheckins.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null}
            },
            new String [] {
                "ID", "Mã QR/ID", "Họ tên", "Gói tập", "Thời gian điểm danh", "Trạng thái", "Ghi chú"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane1.setViewportView(jTableCheckins);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanelResult, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jScrollPane1)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jTextFieldScanCode)
                        .addGap(12, 12, 12)
                        .addComponent(jButtonCheckin, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelHint)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabelFilter)
                                .addGap(10, 10, 10)
                                .addComponent(jComboBoxFilter, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(12, 12, 12)
                                .addComponent(jButtonReload)))
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addGap(20, 20, 20))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(jLabelHint)
                .addGap(8, 8, 8)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jTextFieldScanCode, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jButtonCheckin, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(12, 12, 12)
                .addComponent(jPanelResult, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(14, 14, 14)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabelFilter)
                    .addComponent(jComboBoxFilter, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jButtonReload))
                .addGap(10, 10, 10)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 320, Short.MAX_VALUE)
                .addGap(18, 18, 18))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void jTextFieldScanCodeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jTextFieldScanCodeActionPerformed
        performCheckin();
    }//GEN-LAST:event_jTextFieldScanCodeActionPerformed

    private void jButtonCheckinActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButtonCheckinActionPerformed
        performCheckin();
    }//GEN-LAST:event_jButtonCheckinActionPerformed

    private void jComboBoxFilterActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jComboBoxFilterActionPerformed
        loadData();
    }//GEN-LAST:event_jComboBoxFilterActionPerformed

    private void jButtonReloadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButtonReloadActionPerformed
        loadData();
    }//GEN-LAST:event_jButtonReloadActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton jButtonCheckin;
    private javax.swing.JButton jButtonReload;
    private javax.swing.JComboBox<String> jComboBoxFilter;
    private javax.swing.JLabel jLabelFilter;
    private javax.swing.JLabel jLabelHint;
    private javax.swing.JLabel jLabelResultDetail;
    private javax.swing.JLabel jLabelResultStatus;
    private javax.swing.JPanel jPanelResult;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable jTableCheckins;
    private javax.swing.JTextField jTextFieldScanCode;
    // End of variables declaration//GEN-END:variables
}
