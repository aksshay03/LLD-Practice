package lrucache;

public class Main {
    public static void main(String[] args)
    {
        Cache<Integer,Integer> cache = new InMemoryCache<>(2, new LRUPolicy<>());
        cache.put(1,1);
        cache.put(2,2);
        System.out.println(cache.get(1));
        cache.put(3,3);
        System.out.println(cache.get(2));

        cache.put(1,1);
        cache.put(1,100);
        System.out.println(cache.get(1));
    }
}
