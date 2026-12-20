// FILE:  backend/src/model/User.java
// OWNER: Member 1 (Team Lead: GitHub setup + backend core + login)
// WHAT IT DOES:
//   The User class: id, username, password hash, role (ADMIN or USER), linked member id.

package model;

public class User {
    public enum Role { ADMIN, USER }

    private final int id;
    private final String username;
    private String passwordHash;   // "salt:hash" - the real password is never stored
    private final Role role;
    private final int memberId;    // the library member linked to this account (0 for the admin)

    public User(int id, String username, String passwordHash, Role role, int memberId) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.memberId = memberId;
    }

    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public int getMemberId() { return memberId; }
    public boolean isAdmin() { return role == Role.ADMIN; }

    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
}
