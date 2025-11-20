import java.util.ArrayList;

public class UserDirectory<T extends Identifiable> {

    // --- Open addressing hash table with linear probing ---

    private static class Entry<T> {
        String key;
        T value;
        boolean deleted;

        Entry(String key, T value) {
            this.key = key;
            this.value = value;
            this.deleted = false;
        }
    }

    private static final double LOAD_FACTOR = 0.7;

    private Entry<T>[] table;
    private int size; // number of *active* elements (non-deleted)
    private MyHashMap<String, T> idToUser;
    private ArrayList<T> allUsers;

    @SuppressWarnings("unchecked")
    public UserDirectory() {
        int initialCapacity = 16; // will resize as needed
        this.table = (Entry<T>[]) new Entry[initialCapacity];
        this.size = 0;
    }

    // --- Public API (same as before) ---

    /**
     * Add a new user.
     * @return true if added, false if an item with the same id already exists.
     */
    public boolean add(T user) {
        if (user == null) return false;
        String key = user.getId();
        if (key == null) return false;

        if (needsResize()) {
            resize();
        }

        int idx = findIndex(key);
        if (idx >= 0 && table[idx] != null && !table[idx].deleted) {
            // key already exists
            return false;
        }

        int insertIdx = findInsertIndex(key);
        table[insertIdx] = new Entry<>(key, user);
        size++;
        return true;
    }

    /**
     * Get user by id.
     * @return the user, or null if not found.
     */
    public T getById(String id) {
        if (id == null) return null;
        int idx = findIndex(id);
        if (idx >= 0 && table[idx] != null && !table[idx].deleted) {
            return table[idx].value;
        }
        return null;
    }

    /**
     * Check if a user with given id exists.
     */
    public boolean containsId(String id) {
        return getById(id) != null;
    }

    /**
     * Remove user with given id.
     * @return true if removed, false if not found.
     */
    public boolean removeById(String id) {
        if (id == null) return false;
        int idx = findIndex(id);
        if (idx >= 0 && table[idx] != null && !table[idx].deleted) {
            table[idx].deleted = true;
            table[idx].value = null;
            size--;
            return true;
        }
        return false;
    }

    /**
     * Number of active users in this directory.
     */
    public int size() {
        return size;
    }

    /**
     * For iterations (e.g., later in request_job); not used heavily in Type1.
     */
    public ArrayList<T> getAll() {
        ArrayList<T> list = new ArrayList<>(size);
        for (Entry<T> e : table) {
            if (e != null && !e.deleted && e.value != null) {
                list.add(e.value);
            }
        }
        return list;
    }

    // --- Internal helpers ---

    private boolean needsResize() {
        // load factor = size / capacity
        return (double) (size + 1) / table.length > LOAD_FACTOR;
    }

    @SuppressWarnings("unchecked")
    private void resize() {
        Entry<T>[] oldTable = table;
        int newCapacity = oldTable.length * 2;
        table = (Entry<T>[]) new Entry[newCapacity];
        size = 0;

        for (Entry<T> e : oldTable) {
            if (e != null && !e.deleted && e.value != null) {
                // re-insert
                int insertIdx = findInsertIndex(e.key);
                table[insertIdx] = new Entry<>(e.key, e.value);
                size++;
            }
        }
    }

    /**
     * Find index of existing key, or -1 if not found.
     */
    private int findIndex(String key) {
        int cap = table.length;
        int hash = normalizeHash(key.hashCode());
        int idx = hash % cap;

        for (int i = 0; i < cap; i++) {
            int probe = (idx + i) % cap;
            Entry<T> e = table[probe];

            if (e == null) {
                // Empty slot, key can't be further
                return -1;
            }
            if (!e.deleted && e.key.equals(key)) {
                return probe;
            }
            // else: keep probing
        }
        return -1;
    }

    /**
     * Find an index suitable for inserting a new key.
     * Prefers the first deleted slot encountered; otherwise a null slot.
     */
    private int findInsertIndex(String key) {
        int cap = table.length;
        int hash = normalizeHash(key.hashCode());
        int idx = hash % cap;
        int firstDeleted = -1;

        for (int i = 0; i < cap; i++) {
            int probe = (idx + i) % cap;
            Entry<T> e = table[probe];

            if (e == null) {
                // free slot
                return (firstDeleted != -1) ? firstDeleted : probe;
            }
            if (e.deleted) {
                if (firstDeleted == -1) {
                    firstDeleted = probe;
                }
                // keep searching in case key already exists later
            } else if (e.key.equals(key)) {
                // found existing; caller should have checked duplicates
                return probe;
            }
        }
        // Table full (should not happen due to resizing)
        return (firstDeleted != -1) ? firstDeleted : 0;
    }

    private int normalizeHash(int h) {
        // Better hash distribution
        h ^= (h >>> 20) ^ (h >>> 12);
        h = h ^ (h >>> 7) ^ (h >>> 4);

        if (h < 0) {
            if (h == Integer.MIN_VALUE) {
                return 0;
            }
            return -h;
        }
        return h;
    }
}
