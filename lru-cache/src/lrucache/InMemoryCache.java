package lrucache;

import java.util.HashMap;
import java.util.Map;

public class InMemoryCache<K, V> implements Cache<K, V> {
    private Map<K, V> mp;
    private final int capacity;
    private EvictionPolicy<K> policy;

    public InMemoryCache(int capacity, EvictionPolicy<K> policy) {
        this.capacity = capacity;
        this.mp = new HashMap<>();
        this.policy = policy;
    }

    @Override
    public synchronized V  get(K key) {
        if (!mp.containsKey(key)) return null;
        policy.keyAccessed(key);
        return mp.get(key);
    }

    @Override
    public synchronized void put(K key, V value) {
        if (!mp.containsKey(key) && mp.size() == capacity) {
            K evictedKey = policy.evictKey();
            mp.remove(evictedKey);
        }
        policy.keyAccessed(key);
        mp.put(key, value);

    }
}
