package model;

/**
 * Menyimpan data pengguna yang sedang login.
 */
public class UserSession {

    private final String username;
    private final String namaLengkap;
    private final String role;

    public UserSession(String username, String namaLengkap, String role) {
        this.username = username;
        this.namaLengkap = namaLengkap;
        this.role = role;
    }

    public String getUsername() {
        return username;
    }

    public String getNamaLengkap() {
        return namaLengkap;
    }

    public String getRole() {
        return role;
    }
}
