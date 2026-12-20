package config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Koneksi ke MySQL (Laragon). Sesuaikan USER/PASSWORD bila berbeda.
 */
public class KoneksiDB {

    private static final String URL =
        "jdbc:mysql://localhost:3306/db_inventaris_lab?connectTimeout=5000&socketTimeout=15000";
    private static final String USER = "root";
    private static final String PASSWORD = ""; // default Laragon: kosong

    private KoneksiDB() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /**
     * Mengubah SQLException menjadi pesan yang mudah dipahami pengguna.
     */
    public static String pesanGalat(SQLException e) {
        String msg = e.getMessage() == null ? "" : e.getMessage();
        int kode = e.getErrorCode();

        if (msg.contains("No suitable driver")) {
            return "Driver MySQL tidak ditemukan.\n"
                 + "Tambahkan file mysql-connector-j-xx.jar ke Libraries project.";
        }
        if (msg.contains("Communications link failure") || msg.contains("Connection refused")
                || msg.contains("connect timed out")) {
            return "Server MySQL tidak dapat dihubungi.\n"
                 + "Pastikan MySQL di Laragon sudah dalam keadaan Start.";
        }
        if (kode == 1049) {
            return "Database db_inventaris_lab belum dibuat.\n"
                 + "Jalankan file database/inventaris_lab.sql di phpMyAdmin.";
        }
        if (kode == 1146) {
            return "Tabel tb_alat_lab belum ada.\n"
                 + "Jalankan file database/inventaris_lab.sql di phpMyAdmin.";
        }
        if (kode == 1045) {
            return "Username atau password MySQL salah.\n"
                 + "Periksa USER dan PASSWORD di config/KoneksiDB.java.";
        }
        if (kode == 1406) {
            return "Data terlalu panjang untuk kolom di database.";
        }
        return msg;
    }
}
