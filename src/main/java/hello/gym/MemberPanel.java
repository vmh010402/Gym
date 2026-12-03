package hello.gym;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/**
 * Tab Quản lý Hội viên và Thẻ / Mã QR.
 */
public class MemberPanel extends javax.swing.JPanel {

    public static class PackageItem {
        public final int id;
        public final String name;
        public final int durationDays;
        public final double price;

        public PackageItem(int id, String name, int durationDays, double price) {
            this.id = id;
            this.name = name;
            this.durationDays = durationDays;
            this.price = price;
        }

        @Override
        public String toString() {
            return name + " (" + durationDays + " ngày)";
        }
    }

    private int intSelectedId = 0;
    private DefaultTableModel model;

    public MemberPanel() {
        initComponents();
        model = new DefaultTableModel(
                new Object[]{"ID", "Mã QR/ID", "Họ tên", "SĐT", "Email", "Gói tập", "Ngày bắt đầu", "Ngày hết hạn", "Trạng thái"},
                0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        jTableMembers.setModel(model);
        jTableMembers.setRowHeight(24);
        jTextFieldStartDate.setText(LocalDate.now().toString());
        jTextFieldStartDate.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { updateEndDatePreview(); }
            @Override
            public void removeUpdate(DocumentEvent e) { updateEndDatePreview(); }
            @Override
            public void changedUpdate(DocumentEvent e) { updateEndDatePreview(); }
        });
    }

    public static void populatePackageCombo(JComboBox<Object> comboBox) throws SQLException {
        Object prevObj = comboBox.getSelectedItem();
        int prevId = (prevObj instanceof PackageItem) ? ((PackageItem) prevObj).id : -1;
        comboBox.removeAllItems();
        String sql = "SELECT id, name, duration_days, price FROM packages ORDER BY id";
        try (Connection conn = MainForm.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                PackageItem item = new PackageItem(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getInt("duration_days"),
                        rs.getDouble("price")
                );
                comboBox.addItem(item);
                if (item.id == prevId) {
                    comboBox.setSelectedItem(item);
                }
            }
        }
    }

    public void loadPackages() {
        try {
            populatePackageCombo(jComboBoxPackage);
            updateEndDatePreview();
        } catch (SQLException e) {
            MainForm.showDbError(this, e, true);
        }
    }

    public void loadData() {
        model.setRowCount(0);
        String keyword = jTextFieldSearch.getText().trim();
        boolean hasKeyword = !keyword.isEmpty();

        String sql = "SELECT m.id, m.member_code, m.name, m.phone, m.email, "
                + "COALESCE(p.name, 'Chưa chọn') AS package_name, m.start_date, m.end_date "
                + "FROM members m LEFT JOIN packages p ON m.package_id = p.id ";
        if (hasKeyword) {
            sql += "WHERE m.member_code LIKE ? OR m.name LIKE ? OR m.phone LIKE ? ";
        }
        sql += "ORDER BY m.id DESC";

        try (Connection conn = MainForm.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (hasKeyword) {
                String pattern = "%" + keyword + "%";
                ps.setString(1, pattern);
                ps.setString(2, pattern);
                ps.setString(3, pattern);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate endDate = rs.getDate("end_date").toLocalDate();
                    model.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("member_code"),
                        rs.getString("name"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("package_name"),
                        rs.getDate("start_date").toString(),
                        endDate.toString(),
                        MainForm.getCardStatus(endDate)
                    });
                }
            }
        } catch (SQLException e) {
            MainForm.showDbError(this, e, true);
        }
    }

    private void updateEndDatePreview() {
        Object selected = jComboBoxPackage.getSelectedItem();
        if (!(selected instanceof PackageItem)) {
            jTextFieldEndDate.setText("");
            return;
        }
        PackageItem pkg = (PackageItem) selected;
        try {
            LocalDate start = LocalDate.parse(jTextFieldStartDate.getText().trim());
            jTextFieldEndDate.setText(start.plusDays(pkg.durationDays).toString());
        } catch (DateTimeParseException ex) {
            jTextFieldEndDate.setText("");
        }
    }

    private void clearFields() {
        jTextFieldCode.setText("");
        jTextFieldName.setText("");
        jTextFieldPhone.setText("");
        jTextFieldEmail.setText("");
        if (jComboBoxPackage.getItemCount() > 0) {
            jComboBoxPackage.setSelectedIndex(0);
        }
        jTextFieldStartDate.setText(LocalDate.now().toString());
        updateEndDatePreview();
        jTableMembers.clearSelection();
        intSelectedId = 0;
    }

    private LocalDate parseAndValidate(PackageItem[] outPkg) {
        if (jTextFieldCode.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập hoặc tạo Mã QR/ID hội viên!");
            jTextFieldCode.requestFocus();
            return null;
        }
        if (jTextFieldName.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập họ tên hội viên!");
            jTextFieldName.requestFocus();
            return null;
        }
        Object selected = jComboBoxPackage.getSelectedItem();
        if (!(selected instanceof PackageItem)) {
            JOptionPane.showMessageDialog(this, "Chưa có gói tập nào! Vui lòng thêm gói tập trước.");
            return null;
        }
        outPkg[0] = (PackageItem) selected;
        try {
            return LocalDate.parse(jTextFieldStartDate.getText().trim());
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Ngày bắt đầu phải đúng định dạng yyyy-MM-dd (ví dụ: 2026-12-01)!");
            jTextFieldStartDate.requestFocus();
            return null;
        }
    }

    private void showMemberCardDialog() {
        int viewRow = jTableMembers.getSelectedRow();
        if (viewRow == -1) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một hội viên trong bảng để xem thẻ QR!");
            return;
        }
        int row = jTableMembers.convertRowIndexToModel(viewRow);
        String code = String.valueOf(model.getValueAt(row, 1));
        String name = String.valueOf(model.getValueAt(row, 2));
        String pkg = String.valueOf(model.getValueAt(row, 5));
        String start = String.valueOf(model.getValueAt(row, 6));
        String end = String.valueOf(model.getValueAt(row, 7));
        String status = String.valueOf(model.getValueAt(row, 8));

        JFrame owner = (JFrame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Thẻ Hội Viên - " + code, true);
        dialog.setLayout(new BorderLayout(12, 12));
        dialog.setSize(480, 290);
        dialog.setLocationRelativeTo(this);

        JPanel qrPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                drawQrMatrix((Graphics2D) g, code, getWidth(), getHeight());
            }
        };
        qrPanel.setPreferredSize(new Dimension(190, 190));
        qrPanel.setBackground(Color.WHITE);
        qrPanel.setBorder(BorderFactory.createLineBorder(Color.GRAY));

        JPanel infoPanel = new JPanel(new GridBagLayout());
        infoPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.WEST;

        JLabel lblTitle = new JLabel("THẺ HỘI VIÊN GYM / YOGA");
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 15));
        lblTitle.setForeground(new Color(0, 102, 153));

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        infoPanel.add(lblTitle, gbc);
        gbc.gridwidth = 1;

        String[][] rows = {
            {"Mã QR / ID:", code},
            {"Họ tên:", name},
            {"Gói tập:", pkg},
            {"Ngày bắt đầu:", start},
            {"Ngày hết hạn:", end},
            {"Trạng thái:", status}
        };
        for (int i = 0; i < rows.length; i++) {
            gbc.gridx = 0; gbc.gridy = i + 1;
            JLabel lblKey = new JLabel(rows[i][0]);
            lblKey.setFont(new Font("SansSerif", Font.BOLD, 12));
            infoPanel.add(lblKey, gbc);

            gbc.gridx = 1;
            infoPanel.add(new JLabel(rows[i][1]), gbc);
        }

        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        centerPanel.add(qrPanel, BorderLayout.WEST);
        centerPanel.add(infoPanel, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnClose = new JButton("Đóng");
        btnClose.addActionListener(e -> dialog.dispose());
        bottomPanel.add(btnClose);

        dialog.add(centerPanel, BorderLayout.CENTER);
        dialog.add(bottomPanel, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private static void drawQrMatrix(Graphics2D g2, String code, int width, int height) {
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, width, height);

        int size = 21;
        int margin = 14;
        int cell = Math.max(4, Math.min(width, height) - 2 * margin) / size;
        int offsetX = (width - cell * size) / 2;
        int offsetY = (height - cell * size) / 2;

        boolean[][] matrix = new boolean[size][size];
        Random rand = new Random(code.hashCode());
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                matrix[r][c] = rand.nextBoolean();
            }
        }
        drawFinderPattern(matrix, 0, 0);
        drawFinderPattern(matrix, 0, size - 7);
        drawFinderPattern(matrix, size - 7, 0);

        g2.setColor(Color.BLACK);
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if (matrix[r][c]) {
                    g2.fillRect(offsetX + c * cell, offsetY + r * cell, cell, cell);
                }
            }
        }
    }

    private static void drawFinderPattern(boolean[][] matrix, int startR, int startC) {
        for (int r = 0; r < 7; r++) {
            for (int c = 0; c < 7; c++) {
                boolean border = r == 0 || r == 6 || c == 0 || c == 6;
                boolean inner = r >= 2 && r <= 4 && c >= 2 && c <= 4;
                matrix[startR + r][startC + c] = border || inner;
            }
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabelCode = new javax.swing.JLabel();
        jTextFieldCode = new javax.swing.JTextField();
        jButtonGenCode = new javax.swing.JButton();
        jLabelName = new javax.swing.JLabel();
        jTextFieldName = new javax.swing.JTextField();
        jLabelPhone = new javax.swing.JLabel();
        jTextFieldPhone = new javax.swing.JTextField();
        jLabelEmail = new javax.swing.JLabel();
        jTextFieldEmail = new javax.swing.JTextField();
        jLabelPackage = new javax.swing.JLabel();
        jComboBoxPackage = new javax.swing.JComboBox<>();
        jLabelStartDate = new javax.swing.JLabel();
        jTextFieldStartDate = new javax.swing.JTextField();
        jLabelEndDate = new javax.swing.JLabel();
        jTextFieldEndDate = new javax.swing.JTextField();
        jButtonCreate = new javax.swing.JButton();
        jButtonUpdate = new javax.swing.JButton();
        jButtonDelete = new javax.swing.JButton();
        jButtonClear = new javax.swing.JButton();
        jButtonShowQr = new javax.swing.JButton();
        jLabelSearch = new javax.swing.JLabel();
        jTextFieldSearch = new javax.swing.JTextField();
        jButtonSearch = new javax.swing.JButton();
        jButtonShowAll = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        jTableMembers = new javax.swing.JTable();

        jLabelCode.setText("Mã QR / ID:");

        jButtonGenCode.setText("Tạo mã");
        jButtonGenCode.addActionListener(this::jButtonGenCodeActionPerformed);

        jLabelName.setText("Họ tên:");

        jLabelPhone.setText("Số điện thoại:");

        jLabelEmail.setText("Email:");

        jLabelPackage.setText("Gói tập:");

        jComboBoxPackage.addActionListener(this::jComboBoxPackageActionPerformed);

        jLabelStartDate.setText("Ngày bắt đầu (yyyy-MM-dd):");

        jLabelEndDate.setText("Ngày hết hạn:");

        jTextFieldEndDate.setEditable(false);

        jButtonCreate.setText("Thêm");
        jButtonCreate.addActionListener(this::jButtonCreateActionPerformed);

        jButtonUpdate.setText("Sửa");
        jButtonUpdate.addActionListener(this::jButtonUpdateActionPerformed);

        jButtonDelete.setText("Xóa");
        jButtonDelete.addActionListener(this::jButtonDeleteActionPerformed);

        jButtonClear.setText("Làm mới");
        jButtonClear.addActionListener(this::jButtonClearActionPerformed);

        jButtonShowQr.setText("Xem Thẻ / Mã QR");
        jButtonShowQr.addActionListener(this::jButtonShowQrActionPerformed);

        jLabelSearch.setText("Tìm theo Mã QR/ID, Họ tên hoặc SĐT:");

        jTextFieldSearch.addActionListener(this::jTextFieldSearchActionPerformed);

        jButtonSearch.setText("Tìm kiếm");
        jButtonSearch.addActionListener(this::jButtonSearchActionPerformed);

        jButtonShowAll.setText("Hiện tất cả");
        jButtonShowAll.addActionListener(this::jButtonShowAllActionPerformed);

        jTableMembers.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null, null}
            },
            new String [] {
                "ID", "Mã QR/ID", "Họ tên", "SĐT", "Email", "Gói tập", "Ngày bắt đầu", "Ngày hết hạn", "Trạng thái"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jTableMembers.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jTableMembersMouseClicked(evt);
            }
        });
        jScrollPane1.setViewportView(jTableMembers);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabelSearch)
                        .addGap(10, 10, 10)
                        .addComponent(jTextFieldSearch, javax.swing.GroupLayout.DEFAULT_SIZE, 260, Short.MAX_VALUE)
                        .addGap(10, 10, 10)
                        .addComponent(jButtonSearch)
                        .addGap(10, 10, 10)
                        .addComponent(jButtonShowAll)
                        .addGap(120, 120, 120))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelCode, javax.swing.GroupLayout.PREFERRED_SIZE, 95, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabelPhone, javax.swing.GroupLayout.PREFERRED_SIZE, 95, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabelPackage, javax.swing.GroupLayout.PREFERRED_SIZE, 95, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabelEndDate, javax.swing.GroupLayout.PREFERRED_SIZE, 95, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(10, 10, 10)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(layout.createSequentialGroup()
                                        .addComponent(jTextFieldCode, javax.swing.GroupLayout.DEFAULT_SIZE, 170, Short.MAX_VALUE)
                                        .addGap(6, 6, 6)
                                        .addComponent(jButtonGenCode))
                                    .addComponent(jTextFieldPhone)
                                    .addComponent(jComboBoxPackage, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(jTextFieldEndDate))
                                .addGap(24, 24, 24)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelName, javax.swing.GroupLayout.PREFERRED_SIZE, 135, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabelEmail, javax.swing.GroupLayout.PREFERRED_SIZE, 135, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabelStartDate, javax.swing.GroupLayout.PREFERRED_SIZE, 135, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGap(10, 10, 10)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jTextFieldName, javax.swing.GroupLayout.DEFAULT_SIZE, 260, Short.MAX_VALUE)
                                    .addComponent(jTextFieldEmail)
                                    .addComponent(jTextFieldStartDate)))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(jButtonCreate)
                                .addGap(14, 14, 14)
                                .addComponent(jButtonUpdate)
                                .addGap(14, 14, 14)
                                .addComponent(jButtonDelete)
                                .addGap(14, 14, 14)
                                .addComponent(jButtonClear)
                                .addGap(14, 14, 14)
                                .addComponent(jButtonShowQr)
                                .addGap(0, 0, Short.MAX_VALUE)))))
                .addGap(20, 20, 20))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabelCode)
                    .addComponent(jTextFieldCode, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jButtonGenCode)
                    .addComponent(jLabelName)
                    .addComponent(jTextFieldName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabelPhone)
                    .addComponent(jTextFieldPhone, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabelEmail)
                    .addComponent(jTextFieldEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabelPackage)
                    .addComponent(jComboBoxPackage, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabelStartDate)
                    .addComponent(jTextFieldStartDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabelEndDate)
                    .addComponent(jTextFieldEndDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(12, 12, 12)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jButtonCreate)
                    .addComponent(jButtonUpdate)
                    .addComponent(jButtonDelete)
                    .addComponent(jButtonClear)
                    .addComponent(jButtonShowQr))
                .addGap(12, 12, 12)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabelSearch)
                    .addComponent(jTextFieldSearch, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jButtonSearch)
                    .addComponent(jButtonShowAll))
                .addGap(12, 12, 12)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 320, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void jButtonGenCodeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButtonGenCodeActionPerformed
        String sql = "SELECT COALESCE(MAX(id), 0) + 1 AS next_id FROM members";
        try (Connection conn = MainForm.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                int nextId = rs.getInt("next_id");
                jTextFieldCode.setText(String.format("GYM%03d", nextId));
            }
        } catch (SQLException e) {
            jTextFieldCode.setText("GYM" + (System.currentTimeMillis() % 10000));
        }
    }//GEN-LAST:event_jButtonGenCodeActionPerformed

    private void jComboBoxPackageActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jComboBoxPackageActionPerformed
        updateEndDatePreview();
    }//GEN-LAST:event_jComboBoxPackageActionPerformed

    private void jButtonCreateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButtonCreateActionPerformed
        PackageItem[] outPkg = new PackageItem[1];
        LocalDate startDate = parseAndValidate(outPkg);
        if (startDate == null) {
            return;
        }
        LocalDate endDate = startDate.plusDays(outPkg[0].durationDays);

        String sql = "INSERT INTO members (member_code, name, phone, email, package_id, start_date, end_date) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = MainForm.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, jTextFieldCode.getText().trim());
            ps.setString(2, jTextFieldName.getText().trim());
            ps.setString(3, jTextFieldPhone.getText().trim());
            ps.setString(4, jTextFieldEmail.getText().trim());
            ps.setInt(5, outPkg[0].id);
            ps.setDate(6, Date.valueOf(startDate));
            ps.setDate(7, Date.valueOf(endDate));
            if (ps.executeUpdate() > 0) {
                JOptionPane.showMessageDialog(this, "Thêm hội viên thành công!");
                clearFields();
                loadData();
            }
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().toLowerCase().contains("duplicate")) {
                JOptionPane.showMessageDialog(this, "Mã QR/ID này đã tồn tại! Vui lòng chọn mã khác.");
            } else {
                MainForm.showDbError(this, e, false);
            }
        }
    }//GEN-LAST:event_jButtonCreateActionPerformed

    private void jButtonUpdateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButtonUpdateActionPerformed
        if (intSelectedId <= 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn hội viên cần sửa từ bảng!");
            return;
        }
        PackageItem[] outPkg = new PackageItem[1];
        LocalDate startDate = parseAndValidate(outPkg);
        if (startDate == null) {
            return;
        }
        LocalDate endDate = startDate.plusDays(outPkg[0].durationDays);

        String sql = "UPDATE members SET member_code = ?, name = ?, phone = ?, email = ?, "
                + "package_id = ?, start_date = ?, end_date = ? WHERE id = ?";
        try (Connection conn = MainForm.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, jTextFieldCode.getText().trim());
            ps.setString(2, jTextFieldName.getText().trim());
            ps.setString(3, jTextFieldPhone.getText().trim());
            ps.setString(4, jTextFieldEmail.getText().trim());
            ps.setInt(5, outPkg[0].id);
            ps.setDate(6, Date.valueOf(startDate));
            ps.setDate(7, Date.valueOf(endDate));
            ps.setInt(8, intSelectedId);
            if (ps.executeUpdate() > 0) {
                JOptionPane.showMessageDialog(this, "Cập nhật hội viên thành công!");
                clearFields();
                loadData();
            }
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().toLowerCase().contains("duplicate")) {
                JOptionPane.showMessageDialog(this, "Mã QR/ID này đã tồn tại! Vui lòng chọn mã khác.");
            } else {
                MainForm.showDbError(this, e, false);
            }
        }
    }//GEN-LAST:event_jButtonUpdateActionPerformed

    private void jButtonDeleteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButtonDeleteActionPerformed
        if (intSelectedId <= 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn hội viên cần xóa từ bảng!");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc chắn muốn xóa hội viên này? (Lịch sử điểm danh cũng sẽ bị xóa)",
                "Xác nhận xóa",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        String sql = "DELETE FROM members WHERE id = ?";
        try (Connection conn = MainForm.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, intSelectedId);
            if (ps.executeUpdate() > 0) {
                JOptionPane.showMessageDialog(this, "Xóa hội viên thành công!");
                clearFields();
                loadData();
            }
        } catch (SQLException e) {
            MainForm.showDbError(this, e, false);
        }
    }//GEN-LAST:event_jButtonDeleteActionPerformed

    private void jButtonClearActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButtonClearActionPerformed
        clearFields();
    }//GEN-LAST:event_jButtonClearActionPerformed

    private void jButtonShowQrActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButtonShowQrActionPerformed
        showMemberCardDialog();
    }//GEN-LAST:event_jButtonShowQrActionPerformed

    private void jTextFieldSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jTextFieldSearchActionPerformed
        loadData();
    }//GEN-LAST:event_jTextFieldSearchActionPerformed

    private void jButtonSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButtonSearchActionPerformed
        loadData();
    }//GEN-LAST:event_jButtonSearchActionPerformed

    private void jButtonShowAllActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButtonShowAllActionPerformed
        jTextFieldSearch.setText("");
        loadData();
    }//GEN-LAST:event_jButtonShowAllActionPerformed

    private void jTableMembersMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jTableMembersMouseClicked
        int viewRow = jTableMembers.getSelectedRow();
        if (viewRow == -1) {
            return;
        }
        int row = jTableMembers.convertRowIndexToModel(viewRow);
        intSelectedId = (int) model.getValueAt(row, 0);
        jTextFieldCode.setText(String.valueOf(model.getValueAt(row, 1)));
        jTextFieldName.setText(String.valueOf(model.getValueAt(row, 2)));
        Object phoneObj = model.getValueAt(row, 3);
        jTextFieldPhone.setText(phoneObj != null ? phoneObj.toString() : "");
        Object emailObj = model.getValueAt(row, 4);
        jTextFieldEmail.setText(emailObj != null ? emailObj.toString() : "");

        String pkgName = String.valueOf(model.getValueAt(row, 5));
        for (int i = 0; i < jComboBoxPackage.getItemCount(); i++) {
            Object item = jComboBoxPackage.getItemAt(i);
            if (item instanceof PackageItem && ((PackageItem) item).name.equals(pkgName)) {
                jComboBoxPackage.setSelectedIndex(i);
                break;
            }
        }
        jTextFieldStartDate.setText(String.valueOf(model.getValueAt(row, 6)));
        jTextFieldEndDate.setText(String.valueOf(model.getValueAt(row, 7)));
    }//GEN-LAST:event_jTableMembersMouseClicked

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton jButtonClear;
    private javax.swing.JButton jButtonCreate;
    private javax.swing.JButton jButtonDelete;
    private javax.swing.JButton jButtonGenCode;
    private javax.swing.JButton jButtonSearch;
    private javax.swing.JButton jButtonShowAll;
    private javax.swing.JButton jButtonShowQr;
    private javax.swing.JButton jButtonUpdate;
    private javax.swing.JComboBox<Object> jComboBoxPackage;
    private javax.swing.JLabel jLabelCode;
    private javax.swing.JLabel jLabelEmail;
    private javax.swing.JLabel jLabelEndDate;
    private javax.swing.JLabel jLabelName;
    private javax.swing.JLabel jLabelPackage;
    private javax.swing.JLabel jLabelPhone;
    private javax.swing.JLabel jLabelSearch;
    private javax.swing.JLabel jLabelStartDate;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable jTableMembers;
    private javax.swing.JTextField jTextFieldCode;
    private javax.swing.JTextField jTextFieldEmail;
    private javax.swing.JTextField jTextFieldEndDate;
    private javax.swing.JTextField jTextFieldName;
    private javax.swing.JTextField jTextFieldPhone;
    private javax.swing.JTextField jTextFieldSearch;
    private javax.swing.JTextField jTextFieldStartDate;
    // End of variables declaration//GEN-END:variables
}
