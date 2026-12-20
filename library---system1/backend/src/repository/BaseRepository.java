// FILE:  backend/src/repository/BaseRepository.java
// OWNER: Member 1 (Team Lead: GitHub setup + backend core + login)
// WHAT IT DOES:
//   Shared repository logic: keep records in memory, find / save / delete, next id, rewrite the data file after every change.

package repository;

import util.TsvFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Keeps all records in memory and rewrites the data file after every change.
 * Subclasses only describe how one record maps to a row of text.
 */
public abstract class BaseRepository<T> {
    private final List<T> items = new ArrayList<>();
    private final Path file;

    protected BaseRepository(Path file) {
        this.file = file;
    }

    protected abstract String[] toRow(T item);
    protected abstract T fromRow(String[] row);
    protected abstract int idOf(T item);

    public boolean fileExists() { return Files.exists(file); }

    public synchronized void load() {
        items.clear();
        for (String[] row : TsvFile.read(file)) items.add(fromRow(row));
    }

    public synchronized List<T> findAll() { return new ArrayList<>(items); }

    public synchronized Optional<T> findById(int id) {
        for (T item : items) if (idOf(item) == id) return Optional.of(item);
        return Optional.empty();
    }

    public synchronized T save(T item) {
        int index = -1;
        for (int i = 0; i < items.size(); i++) if (idOf(items.get(i)) == idOf(item)) index = i;
        if (index >= 0) items.set(index, item); else items.add(item);
        persist();
        return item;
    }

    public synchronized boolean delete(int id) {
        boolean removed = items.removeIf(item -> idOf(item) == id);
        if (removed) persist();
        return removed;
    }

    public synchronized int nextId() {
        int max = 0;
        for (T item : items) max = Math.max(max, idOf(item));
        return max + 1;
    }

    private void persist() {
        List<String[]> rows = new ArrayList<>();
        for (T item : items) rows.add(toRow(item));
        TsvFile.write(file, rows);
    }
}
