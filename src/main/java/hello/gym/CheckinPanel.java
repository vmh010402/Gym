package hello.gym;

import java.awt.Color;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import hello.gym.manager.CheckinManager;
import hello.gym.manager.CheckinManager.CheckinOutcome;
import hello.gym.model.CheckinLog;
import hello.gym.model.Member;

/**
 * Tab Điểm danh hội viên bằng mã QR / ID.
 */
public class CheckinPanel extends javax.swing.JPanel {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private DefaultTableModel model;
    private final CheckinManager checkinManager = new CheckinManager();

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
        try {
            for (CheckinLog log : checkinManager.getHistory(todayOnly)) {
                String timeStr = log.getCheckinTime() == null ? "" : log.getCheckinTime().format(TIME_FMT);
                model.addRow(new Object[]{
                    log.getId(),
                    log.getMemberCode(),
                    log.getMemberName(),
                    log.getPackageName(),
                    timeStr,
                    log.getStatus(),
                    log.getNote()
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

        try {
            CheckinOutcome outcome = checkinManager.checkIn(code);
            if (outcome == null) {
                setResultBanner(new Color(255, 235, 238), new Color(183, 28, 28),
                        "KHÔNG TÌM THẤY HỘI VIÊN",
                        "Không có hội viên nào khớp với mã: " + code);
                jTextFieldScanCode.selectAll();
                jTextFieldScanCode.requestFocusInWindow();
                return;
            }
            Member member = outcome.getMember();
            String memberCode = member.getMemberCode();
            String memberName = member.getName();
            String packageName = member.getPackageName();
            long daysLeft = outcome.getDaysLeft();

            if ("LOCKED".equals(outcome.getResult())) {
                setResultBanner(new Color(255, 235, 238), new Color(183, 28, 28),
                        "TỪ CHỐI - HỘI VIÊN ĐANG BỊ KHÓA (" + memberCode + ")",
                        "Hội viên: " + memberName + " | " + outcome.getNote());
                loadData();
            } else if ("NO_PACKAGE".equals(outcome.getResult())) {
                setResultBanner(new Color(255, 248, 225), new Color(230, 81, 0),
                        "TỪ CHỐI - CHƯA CÓ GÓI TẬP (" + memberCode + ")",
                        "Hội viên: " + memberName + " | " + outcome.getNote());
                loadData();
            } else if ("EXPIRED".equals(outcome.getResult())) {
                setResultBanner(
                        new Color(255, 235, 238),
                        new Color(183, 28, 28),
                        "TỪ CHỐI - THẺ ĐÃ HẾT HẠN (" + memberCode + ")",
                        "Hội viên: " + memberName + " | Gói: " + packageName
                                + " | Hết hạn ngày: " + member.getEndDate() + " (" + outcome.getNote() + ")"
                );
                loadData();
                JOptionPane.showMessageDialog(
                        this,
                        "Thẻ của hội viên " + memberName + " (" + memberCode + ") đã hết hạn!\n"
                                + "Vui lòng chuyển sang tab 'Theo dõi Hạn thẻ' để gia hạn.",
                        "Cảnh báo hết hạn thẻ",
                        JOptionPane.WARNING_MESSAGE
                );
            } else {
                Color bg = daysLeft <= 7 ? new Color(255, 248, 225) : new Color(232, 245, 233);
                Color fg = daysLeft <= 7 ? new Color(230, 81, 0) : new Color(27, 94, 32);

                setResultBanner(
                        bg,
                        fg,
                        "ĐIỂM DANH THÀNH CÔNG (" + memberCode + ")",
                        "Hội viên: " + memberName + " | Gói: " + packageName
                                + " | Hạn thẻ: " + member.getEndDate() + " (" + outcome.getNote() + ")"
                );
                loadData();
            }

            jTextFieldScanCode.setText("");
            jTextFieldScanCode.requestFocusInWindow();
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        } catch (SQLException e) {
            MainForm.showDbError(this, e, false);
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
        ButtonCheckQR = new javax.swing.JButton();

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
                    .addComponent(jLabelResultDetail, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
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

        ButtonCheckQR.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        ButtonCheckQR.setText("quét QR");
        ButtonCheckQR.addActionListener(this::ButtonCheckQRActionPerformed);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jPanelResult, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(jScrollPane1)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabelFilter)
                                .addGap(10, 10, 10)
                                .addComponent(jComboBoxFilter, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(12, 12, 12)
                                .addComponent(jButtonReload)
                                .addGap(0, 0, Short.MAX_VALUE))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jTextFieldScanCode)
                                .addGap(18, 18, 18)
                                .addComponent(jButtonCheckin, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(18, 18, 18)
                                .addComponent(ButtonCheckQR, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)))
                        .addGap(14, 14, 14))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabelHint)
                        .addGap(119, 427, Short.MAX_VALUE))))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(jLabelHint)
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jTextFieldScanCode, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jButtonCheckin, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(ButtonCheckQR, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(12, 12, 12)
                .addComponent(jPanelResult, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(14, 14, 14)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabelFilter)
                    .addComponent(jComboBoxFilter, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jButtonReload))
                .addGap(10, 10, 10)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 310, Short.MAX_VALUE)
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

    private void ButtonCheckQRActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ButtonCheckQRActionPerformed
    Camera cam = new Camera(this);
    cam.setVisible(true);
        
    }//GEN-LAST:event_ButtonCheckQRActionPerformed

    public void nhanDuLieu(String data) {
        jTextFieldScanCode.setText(data);
        performCheckin();
    }
    
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton ButtonCheckQR;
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
