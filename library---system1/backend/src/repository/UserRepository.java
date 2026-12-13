// FILE:  backend/src/repository/UserRepository.java
// OWNER: Member 1 (Team Lead: GitHub setup + backend core + login)
// WHAT IT DOES:
//   Repository for User accounts (users.tsv) + find by username.

package repository;

import model.User;

import java.nio.file.Path;
import java.util.Optional;

public class UserRepository extends BaseRepository<User> {
    public UserRepository(Path file) { super(file); }

    @Override protected int idOf(User u) { return u.getId(); }

    @Override protected String[] toRow(User u) {
        return new String[]{String.valueOf(u.getId()), u.getUsername(), u.getPasswordHash(),
                u.getRole().name(), String.valueOf(u.getMemberId())};
    }

    @Override protected User fromRow(String[] r) {
        return new User(Integer.parseInt(r[0]), r[1], r[2], User.Role.valueOf(r[3]), Integer.parseInt(r[4]));
    }

    public Optional<User> findByUsername(String username) {
        return findAll().stream().filter(u -> u.getUsername().equalsIgnoreCase(username)).findFirst();
    }
}
