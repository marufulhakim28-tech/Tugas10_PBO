/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JDialog.java to edit this template
 */
package view;

import config.KoneksiDB;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

/**
 * Dialog data alat laboratorium (tabel tb_alat_lab): Create & Read.
 *
 * @author Lenovo
 */
public class DialogAlatLab extends javax.swing.JDialog {

    private static final int STOK_MAKS = 100000;

    private DefaultTableModel tableModel;
    private final boolean bisaTambah;
    private boolean modeUbah = false; // true = sedang mengubah/menghapus data terpilih
    private String kodeAsli = null;   // kode alat sebelum diedit (kunci untuk UPDATE/DELETE)

    /**
     * Creates new form DialogAlatLab
     *
     * @param bisaTambah true untuk Admin Lab (boleh tambah data),
     *                   false untuk Pengunjung (hanya lihat)
     */
    public DialogAlatLab(java.awt.Frame parent, boolean modal, boolean bisaTambah) {
        super(parent, modal);
        this.bisaTambah = bisaTambah;
        initComponents();

        String[] kolom = {"Kode Alat", "Nama Alat", "Prodi Lab", "Stok"};
        tableModel = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblAlat.setModel(tableModel);

        // Atur lebar kolom tabel (total sekitar 760 px)
        int[] lebar = {120, 300, 220, 120};
        for (int i = 0; i < lebar.length; i++) {
            tblAlat.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }

        // Klik baris tabel -> data masuk ke form untuk diubah
        tblAlat.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariTabel();
            }
        });

        // Admin Lab: boleh tambah & ubah data. Pengunjung: read-only
        txtKode.setEnabled(bisaTambah);
        txtNama.setEnabled(bisaTambah);
        cmbProdi.setEnabled(bisaTambah);
        txtStok.setEnabled(bisaTambah);
        btnSimpan.setEnabled(bisaTambah);
        aturMode(false);

        setTitle(bisaTambah ? "Data Alat Laboratorium - Mode Admin Lab (bisa tambah, ubah & hapus data)"
                            : "Data Alat Laboratorium - Mode Pengunjung (hanya lihat)");
        setLocationRelativeTo(parent);
        tampilData("");
    }

    /** READ: menampilkan data alat (semua, atau yang cocok dengan kata kunci). */
    private void tampilData(String kata) {
        tableModel.setRowCount(0);
        String sql = "SELECT kode_alat, nama_alat, prodi_lab, stok FROM tb_alat_lab "
                   + "WHERE kode_alat LIKE ? OR nama_alat LIKE ? OR prodi_lab LIKE ? "
                   + "ORDER BY kode_alat ASC";
        long totalStok = 0;

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            String pola = "%" + kata + "%";
            ps.setString(1, pola);
            ps.setString(2, pola);
            ps.setString(3, pola);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int stok = rs.getInt("stok");
                    totalStok += stok;
                    tableModel.addRow(new Object[]{
                        rs.getString("kode_alat"),
                        rs.getString("nama_alat"),
                        rs.getString("prodi_lab"),
                        stok
                    });
                }
            }

            String info = "Terhubung ke db_inventaris_lab | " + tableModel.getRowCount()
                        + " jenis alat | total stok " + totalStok;
            if (!kata.isEmpty()) {
                info += " | hasil pencarian: \"" + kata + "\"";
            }
            lblStatusDB.setText(info);

            if (tableModel.getRowCount() == 0 && !kata.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                    "Tidak ada alat yang cocok dengan \"" + kata + "\".",
                    "Pencarian", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (SQLException e) {
            lblStatusDB.setText("Koneksi Gagal!");
            JOptionPane.showMessageDialog(this,
                "Gagal memuat data:\n" + KoneksiDB.pesanGalat(e),
                "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** editMode=true: sedang mengubah data terpilih; false: mode tambah data baru. */
    private void aturMode(boolean editMode) {
        modeUbah = editMode;
        btnSimpan.setEnabled(bisaTambah && !editMode);
        btnUbah.setEnabled(bisaTambah && editMode);
        btnHapus.setEnabled(bisaTambah && editMode);
        btnReset.setEnabled(bisaTambah);
        if (!editMode) {
            kodeAsli = null;
        }
    }

    private void pilihProdi(String prodi) {
        for (int i = 0; i < cmbProdi.getItemCount(); i++) {
            if (cmbProdi.getItemAt(i).equalsIgnoreCase(prodi)) {
                cmbProdi.setSelectedIndex(i);
                return;
            }
        }
    }

    private void isiFormDariTabel() {
        int row = tblAlat.getSelectedRow();
        if (row < 0 || !bisaTambah) {
            return;
        }
        kodeAsli = String.valueOf(tableModel.getValueAt(row, 0)); // simpan kode lama
        txtKode.setText(kodeAsli);
        txtNama.setText(String.valueOf(tableModel.getValueAt(row, 1)));
        pilihProdi(String.valueOf(tableModel.getValueAt(row, 2)));
        txtStok.setText(String.valueOf(tableModel.getValueAt(row, 3)));
        aturMode(true);
    }

    private void resetForm() {
        tblAlat.clearSelection();
        txtKode.setText("");
        txtNama.setText("");
        cmbProdi.setSelectedIndex(0);
        txtStok.setText("0");
        aturMode(false);
        txtKode.requestFocus();
    }

    /**
     * Membaca & memvalidasi isi form (dipakai Simpan dan Ubah).
     * Mengembalikan {kode, nama, prodi, stok} atau null bila input tidak valid.
     */
    private Object[] bacaInput() {
        String kode = txtKode.getText().trim().toUpperCase();
        String nama = txtNama.getText().trim();
        String prodi = String.valueOf(cmbProdi.getSelectedItem());
        String rawStok = txtStok.getText().trim();

        if (kode.isEmpty() || nama.isEmpty() || rawStok.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Semua kolom wajib diisi!",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        if (!kode.matches("[A-Z0-9._-]+") || kode.length() > 20) {
            JOptionPane.showMessageDialog(this,
                "Kode alat hanya boleh huruf, angka, '-', '_' atau '.' (maksimal 20 karakter).\n"
                + "Contoh: SI-001",
                "Kode Tidak Valid", JOptionPane.WARNING_MESSAGE);
            txtKode.requestFocus();
            return null;
        }
        if (nama.length() > 100) {
            JOptionPane.showMessageDialog(this, "Nama alat maksimal 100 karakter!",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            txtNama.requestFocus();
            return null;
        }

        int stok;
        try {
            stok = Integer.parseInt(rawStok);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Stok harus berupa bilangan bulat (contoh: 5)!",
                "Input Error", JOptionPane.ERROR_MESSAGE);
            txtStok.requestFocus();
            return null;
        }
        if (stok < 0 || stok > STOK_MAKS) {
            JOptionPane.showMessageDialog(this,
                "Stok harus antara 0 sampai " + STOK_MAKS + "!",
                "Input Error", JOptionPane.ERROR_MESSAGE);
            txtStok.requestFocus();
            return null;
        }
        return new Object[]{kode, nama, prodi, stok};
    }

    /** CREATE: validasi input lalu INSERT ke tb_alat_lab. */
    private void simpanData() {
        Object[] d = bacaInput();
        if (d == null) {
            return;
        }
        String kode = (String) d[0];

        String sql = "INSERT INTO tb_alat_lab (kode_alat, nama_alat, prodi_lab, stok) VALUES (?, ?, ?, ?)";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, kode);
            ps.setString(2, (String) d[1]);
            ps.setString(3, (String) d[2]);
            ps.setInt(4, (Integer) d[3]);
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Data alat berhasil disimpan ke MySQL!");
            txtCari.setText("");
            tampilData("");
            resetForm();
        } catch (SQLIntegrityConstraintViolationException e) {
            JOptionPane.showMessageDialog(this,
                "Kode alat " + kode + " sudah terdaftar di database!",
                "Kode Duplikat", JOptionPane.WARNING_MESSAGE);
            txtKode.requestFocus();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Gagal menyimpan:\n" + KoneksiDB.pesanGalat(e),
                "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** UPDATE: mengubah data alat terpilih, termasuk kode alat (mis. untuk memperbaiki salah ketik). */
    private void ubahData() {
        if (!modeUbah || kodeAsli == null) {
            JOptionPane.showMessageDialog(this, "Pilih dulu data di tabel yang ingin diubah!",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Object[] d = bacaInput();
        if (d == null) {
            return;
        }
        String kodeBaru = (String) d[0];

        String sql = "UPDATE tb_alat_lab SET kode_alat = ?, nama_alat = ?, prodi_lab = ?, stok = ? "
                   + "WHERE kode_alat = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, kodeBaru);
            ps.setString(2, (String) d[1]);
            ps.setString(3, (String) d[2]);
            ps.setInt(4, (Integer) d[3]);
            ps.setString(5, kodeAsli);
            int baris = ps.executeUpdate();

            if (baris > 0) {
                String pesan = "Data alat berhasil diubah!";
                if (!kodeBaru.equals(kodeAsli)) {
                    pesan += "\nKode alat diganti dari " + kodeAsli + " menjadi " + kodeBaru + ".";
                }
                JOptionPane.showMessageDialog(this, pesan);
            } else {
                JOptionPane.showMessageDialog(this, "Data tidak ditemukan di database.",
                    "Peringatan", JOptionPane.WARNING_MESSAGE);
            }
            tampilData(txtCari.getText().trim());
            resetForm();
        } catch (SQLIntegrityConstraintViolationException e) {
            JOptionPane.showMessageDialog(this,
                "Kode alat " + kodeBaru + " sudah dipakai alat lain!\nGunakan kode yang berbeda.",
                "Kode Duplikat", JOptionPane.WARNING_MESSAGE);
            txtKode.requestFocus();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Gagal mengubah:\n" + KoneksiDB.pesanGalat(e),
                "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** DELETE: menghapus alat terpilih setelah konfirmasi. */
    private void hapusData() {
        if (!modeUbah || kodeAsli == null) {
            JOptionPane.showMessageDialog(this, "Pilih dulu data di tabel yang ingin dihapus!",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int jawab = JOptionPane.showConfirmDialog(this,
            "Hapus alat berikut?\n\nKode : " + kodeAsli + "\nNama : " + txtNama.getText().trim()
            + "\n\nData yang dihapus tidak dapat dikembalikan.",
            "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (jawab != JOptionPane.YES_OPTION) {
            return;
        }

        String sql = "DELETE FROM tb_alat_lab WHERE kode_alat = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, kodeAsli);
            int baris = ps.executeUpdate();

            if (baris > 0) {
                JOptionPane.showMessageDialog(this, "Data alat berhasil dihapus!");
            } else {
                JOptionPane.showMessageDialog(this, "Data tidak ditemukan di database.",
                    "Peringatan", JOptionPane.WARNING_MESSAGE);
            }
            tampilData(txtCari.getText().trim());
            resetForm();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Gagal menghapus:\n" + KoneksiDB.pesanGalat(e),
                "Database Error", JOptionPane.ERROR_MESSAGE);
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

        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        lblCari = new javax.swing.JLabel();
        txtKode = new javax.swing.JTextField();
        txtNama = new javax.swing.JTextField();
        txtStok = new javax.swing.JTextField();
        txtCari = new javax.swing.JTextField();
        cmbProdi = new javax.swing.JComboBox<>();
        btnSimpan = new javax.swing.JButton();
        btnUbah = new javax.swing.JButton();
        btnHapus = new javax.swing.JButton();
        btnReset = new javax.swing.JButton();
        btnRefresh = new javax.swing.JButton();
        btnTutup = new javax.swing.JButton();
        btnCari = new javax.swing.JButton();
        lblStatusDB = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblAlat = new javax.swing.JTable();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Data Alat Laboratorium");

        jLabel1.setText("Kode Alat");

        jLabel2.setText("Nama Alat");

        jLabel3.setText("Prodi Lab");

        jLabel4.setText("Stok");

        lblCari.setText("Cari");

        txtStok.setText("0");

        txtCari.addActionListener(this::txtCariActionPerformed);

        cmbProdi.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Sistem Informasi", "Teknik Industri", "Teknik Sipil", "Teknik Mesin" }));

        btnSimpan.setBackground(new java.awt.Color(0, 153, 0));
        btnSimpan.setForeground(new java.awt.Color(255, 255, 255));
        btnSimpan.setText("Simpan");
        btnSimpan.addActionListener(this::btnSimpanActionPerformed);

        btnUbah.setBackground(new java.awt.Color(0, 153, 0));
        btnUbah.setForeground(new java.awt.Color(255, 255, 255));
        btnUbah.setText("Ubah");
        btnUbah.addActionListener(this::btnUbahActionPerformed);

        btnHapus.setBackground(new java.awt.Color(204, 0, 0));
        btnHapus.setForeground(new java.awt.Color(255, 255, 255));
        btnHapus.setText("Hapus");
        btnHapus.addActionListener(this::btnHapusActionPerformed);

        btnReset.setBackground(new java.awt.Color(255, 153, 0));
        btnReset.setForeground(new java.awt.Color(255, 255, 255));
        btnReset.setText("Reset");
        btnReset.addActionListener(this::btnResetActionPerformed);

        btnRefresh.setBackground(new java.awt.Color(0, 153, 153));
        btnRefresh.setForeground(new java.awt.Color(255, 255, 255));
        btnRefresh.setText("Refresh");
        btnRefresh.addActionListener(this::btnRefreshActionPerformed);

        btnTutup.setBackground(new java.awt.Color(153, 0, 0));
        btnTutup.setForeground(new java.awt.Color(255, 255, 255));
        btnTutup.setText("Tutup");
        btnTutup.addActionListener(this::btnTutupActionPerformed);

        btnCari.setText("Cari");
        btnCari.addActionListener(this::btnCariActionPerformed);

        lblStatusDB.setText(" ");

        tblAlat.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Kode Alat", "Nama Alat", "Prodi Lab", "Stok"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane1.setViewportView(tblAlat);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 760, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblStatusDB)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblCari, javax.swing.GroupLayout.PREFERRED_SIZE, 75, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(10, 10, 10)
                        .addComponent(txtCari, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(10, 10, 10)
                        .addComponent(btnCari))
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                        .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                            .addComponent(btnSimpan)
                            .addGap(15, 15, 15)
                            .addComponent(btnUbah)
                            .addGap(15, 15, 15)
                            .addComponent(btnHapus)
                            .addGap(15, 15, 15)
                            .addComponent(btnReset)
                            .addGap(15, 15, 15)
                            .addComponent(btnRefresh)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(btnTutup))
                        .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 75, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 75, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGap(10, 10, 10)
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(txtKode, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(cmbProdi, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGap(30, 30, 30)
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, 75, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 75, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGap(10, 10, 10)
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(txtNama, javax.swing.GroupLayout.PREFERRED_SIZE, 225, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(txtStok, javax.swing.GroupLayout.PREFERRED_SIZE, 225, javax.swing.GroupLayout.PREFERRED_SIZE)))))
                .addGap(20, 20, 20))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(txtKode, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel2)
                    .addComponent(txtNama, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(12, 12, 12)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel3)
                    .addComponent(cmbProdi, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel4)
                    .addComponent(txtStok, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(20, 20, 20)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnSimpan)
                    .addComponent(btnUbah)
                    .addComponent(btnHapus)
                    .addComponent(btnReset)
                    .addComponent(btnRefresh)
                    .addComponent(btnTutup))
                .addGap(20, 20, 20)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblCari)
                    .addComponent(txtCari, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnCari))
                .addGap(12, 12, 12)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 230, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10, 10, 10)
                .addComponent(lblStatusDB)
                .addGap(15, 15, 15))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void txtCariActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtCariActionPerformed
        tampilData(txtCari.getText().trim());
    }//GEN-LAST:event_txtCariActionPerformed

    private void btnSimpanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSimpanActionPerformed
        simpanData();
    }//GEN-LAST:event_btnSimpanActionPerformed

    private void btnUbahActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUbahActionPerformed
        ubahData();
    }//GEN-LAST:event_btnUbahActionPerformed

    private void btnHapusActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHapusActionPerformed
        hapusData();
    }//GEN-LAST:event_btnHapusActionPerformed

    private void btnResetActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnResetActionPerformed
        resetForm();
    }//GEN-LAST:event_btnResetActionPerformed

    private void btnRefreshActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshActionPerformed
        txtCari.setText("");
        tampilData("");
    }//GEN-LAST:event_btnRefreshActionPerformed

    private void btnTutupActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnTutupActionPerformed
        dispose();
    }//GEN-LAST:event_btnTutupActionPerformed

    private void btnCariActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCariActionPerformed
        tampilData(txtCari.getText().trim());
    }//GEN-LAST:event_btnCariActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCari;
    private javax.swing.JButton btnHapus;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JButton btnReset;
    private javax.swing.JButton btnSimpan;
    private javax.swing.JButton btnTutup;
    private javax.swing.JButton btnUbah;
    private javax.swing.JComboBox<String> cmbProdi;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblCari;
    private javax.swing.JLabel lblStatusDB;
    private javax.swing.JTable tblAlat;
    private javax.swing.JTextField txtCari;
    private javax.swing.JTextField txtKode;
    private javax.swing.JTextField txtNama;
    private javax.swing.JTextField txtStok;
    // End of variables declaration//GEN-END:variables
}
