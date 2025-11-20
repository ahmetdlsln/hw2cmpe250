public class MyHashMap<K, V> {

    private static class Entry<K, V> {
        K key;
        V value;
        Entry<K, V> next;

        Entry(K key, V value, Entry<K, V> next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    private Entry<K, V>[] table;
    private int size;
    private static final double LOAD_FACTOR = 0.75;

    @SuppressWarnings("unchecked")
    public MyHashMap() {
        this.table = (Entry<K, V>[]) new Entry[16];
        this.size = 0;
    }

    @SuppressWarnings("unchecked")
    public MyHashMap(int capacity) {
        if (capacity <= 0) capacity = 16;
        this.table = (Entry<K, V>[]) new Entry[capacity];
        this.size = 0;
    }

    private int index(Object key, int length) {
        int h = key.hashCode() & 0x7fffffff;
        return h % length;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public boolean containsKey(K key) {
        return get(key) != null;
    }

    public V get(K key) {
        if (key == null) return null;
        int idx = index(key, table.length);
        Entry<K, V> e = table[idx];
        while (e != null) {
            if (e.key.equals(key)) {
                return e.value;
            }
            e = e.next;
        }
        return null;
    }

    public V put(K key, V value) {
        if (key == null) return null; // we never store null keys

        if ((double) (size + 1) / table.length > LOAD_FACTOR) {
            rehash();
        }

        int idx = index(key, table.length);
        Entry<K, V> e = table[idx];
        while (e != null) {
            if (e.key.equals(key)) {
                V old = e.value;
                e.value = value;
                return old;
            }
            e = e.next;
        }

        // insert new at head
        table[idx] = new Entry<>(key, value, table[idx]);
        size++;
        return null;
    }

    public V remove(K key) {
        if (key == null) return null;
        int idx = index(key, table.length);
        Entry<K, V> e = table[idx];
        Entry<K, V> prev = null;
        while (e != null) {
            if (e.key.equals(key)) {
                if (prev == null) {
                    table[idx] = e.next;
                } else {
                    prev.next = e.next;
                }
                size--;
                return e.value;
            }
            prev = e;
            e = e.next;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private void rehash() {
        Entry<K, V>[] oldTable = table;
        table = (Entry<K, V>[]) new Entry[oldTable.length * 2];
        size = 0;

        for (Entry<K, V> head : oldTable) {
            Entry<K, V> e = head;
            while (e != null) {
                put(e.key, e.value); // reinsert
                e = e.next;
            }
        }
    }

    // --------- Inner HashSet implementation ---------

    public static class MyHashSet<E> {
        private static final Object PRESENT = new Object();
        private MyHashMap<E, Object> map;

        public MyHashSet() {
            this.map = new MyHashMap<>();
        }

        public boolean add(E e) {
            return map.put(e, PRESENT) == null;
        }

        public boolean contains(E e) {
            return map.containsKey(e);
        }

        public boolean remove(E e) {
            return map.remove(e) != null;
        }

        public int size() {
            return map.size();
        }

        public boolean isEmpty() {
            return map.isEmpty();
        }
    }
}
