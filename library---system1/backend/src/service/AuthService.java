// FILE:  backend/src/service/AuthService.java
// OWNER: Member 1 (Team Lead: GitHub setup + backend core + login)
// WHAT IT DOES:
//   Sign-up, login, the single admin account, password hashing, sessions, change password, delete the account of a deleted member.

package service;

import model.Member;
import model.User;
import repository.UserRepository;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Accounts, passwords and login sessions.
 * - There is exactly one admin account. It is created automatically and can't be created through sign-up.
 * - Anyone can sign up; sign-up always creates a normal USER (and a library member linked to it).
 * - Passwords are stored as salted PBKDF2 hashes. Sessions live in memory (restarting the server logs everyone out).
 */
public class AuthService {
    public static final String ADMIN_USERNAME = "admin";
    public static final String DEFAULT_ADMIN_PASSWORD = "admin123";

    private static final int ITERATIONS = 120_000;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository users;
    private final LibraryService library;
    private final Map<String, Integer> sessions = new ConcurrentHashMap<>(); // token -> user id

    public AuthService(UserRepository users, LibraryService library) {
        this.users = users;
        this.library = library;
    }

    /** Creates the admin account if none exists yet. Returns true when it was just created. */
    public synchronized boolean ensureAdmin(String password) {
        boolean exists = users.findAll().stream().anyMatch(User::isAdmin);
        if (exists) return false;
        users.save(new User(users.nextId(), ADMIN_USERNAME, hash(password), User.Role.ADMIN, 0));
        return true;
    }

    public synchronized User register(String fullName, String email, String username, String password) {
        String name = clean(username);
        if (!name.matches("[A-Za-z0-9_]{3,20}")) {
            throw ApiException.badRequest("Username must be 3-20 characters: letters, numbers or _");
        }
        if (users.findByUsername(name).isPresent()) throw ApiException.badRequest("This username is already taken");
        checkPassword(password);
        if (clean(fullName).isEmpty()) throw ApiException.badRequest("Full name is required");

        Member member = library.addMember(fullName, email, "");   // also validates the name and email
        return users.save(new User(users.nextId(), name, hash(password), User.Role.USER, member.getId()));
    }

    /** Checks the password and returns a new session token. Accepts username or unique member email. */
    public synchronized String login(String usernameOrEmail, String password) {
        String input = clean(usernameOrEmail);
        Optional<User> found = users.findByUsername(input);
        if (found.isEmpty() && input.contains("@")) {
            found = findUniqueUserByEmail(input);
        }
        if (found.isEmpty() || !verify(password, found.get().getPasswordHash())) {
            throw ApiException.unauthorized("Wrong username or password");
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token, found.get().getId());
        return token;
    }

    private Optional<User> findUniqueUserByEmail(String email) {
        User match = null;
        for (User u : users.findAll()) {
            if (u.isAdmin() || u.getMemberId() <= 0) continue;
            Optional<Member> m = library.findMember(u.getMemberId());
            if (m.isPresent() && m.get().getEmail() != null && m.get().getEmail().equalsIgnoreCase(email)) {
                if (match != null) return Optional.empty(); // ambiguous email
                match = u;
            }
        }
        return Optional.ofNullable(match);
    }

    public void logout(String token) {
        if (token != null) sessions.remove(token);
    }

    public synchronized User userForToken(String token) {
        if (token == null) return null;
        Integer id = sessions.get(token);
        return id == null ? null : users.findById(id).orElse(null);
    }

    public synchronized void changePassword(User user, String current, String newPassword) {
        if (!verify(current, user.getPasswordHash())) throw ApiException.badRequest("Your current password is wrong");
        checkPassword(newPassword);
        user.setPasswordHash(hash(newPassword));
        users.save(user);
    }

    /** Removes the login account that belongs to a deleted library member. */
    public synchronized void deleteByMemberId(int memberId) {
        for (User u : users.findAll()) {
            if (!u.isAdmin() && u.getMemberId() == memberId) {
                users.delete(u.getId());
                sessions.values().removeIf(id -> id == u.getId());
            }
        }
    }

    // ---------- password hashing ----------

    private static void checkPassword(String password) {
        if (password == null || password.length() < 6) {
            throw ApiException.badRequest("Password must be at least 6 characters");
        }
    }

    private static String hash(String password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(pbkdf2(password, salt));
    }

    private static boolean verify(String password, String stored) {
        String[] parts = stored.split(":");
        if (parts.length != 2) return false;
        byte[] salt = Base64.getDecoder().decode(parts[0]);
        byte[] expected = Base64.getDecoder().decode(parts[1]);
        return MessageDigest.isEqual(expected, pbkdf2(password == null ? "" : password, salt));
    }

    private static byte[] pbkdf2(String password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing is not available", e);
        }
    }

    private static String clean(String s) { return s == null ? "" : s.trim(); }
}
