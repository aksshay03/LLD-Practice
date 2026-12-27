package lrucache;

public interface EvictionPolicy<K> {
    void keyAccessed(K key);
    K evictKey();
    void keyRemoved(K key);
}
