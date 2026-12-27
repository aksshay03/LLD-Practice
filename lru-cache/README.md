# LRU Cache (Low Level Design)

## 1. Problem statement
Design an in-memory cache with a fixed capacity. When the cache is full and a new key arrives, it removes the **Least Recently Used** key. The eviction rule must be swappable (LRU today, LFU tomorrow).

### Requirements
- `get(key)` returns the value, or `null` if the key is missing.
- `put(key, value)` inserts a new key or updates an existing one.
- Fixed capacity. When full, evict one key before inserting a new key.
- Both `get` and `put` count as a **use** of the key.
- `get` and `put` run in **O(1)**.
- Works for any key and value type (generics `<K, V>`).
- The eviction policy can be changed without editing the cache class.

### Out of scope (covered below as extensions)
TTL expiry, distributed cache, metrics.

## 2. Entities
| Entity | Kind | Why |
|---|---|---|
| `Cache<K, V>` | interface | the contract: `get` and `put` |
| `InMemoryCache<K, V>` | class | owns the value map and the capacity, talks to the policy |
| `EvictionPolicy<K>` | interface | the contract for "who leaves": `keyAccessed`, `evictKey`, `keyRemoved` |
| `LRUPolicy<K>` | class | tracks usage order (map + doubly linked list) |
| `LFUPolicy<K>` | class | follow-up: tracks usage counts (shelves + `minCount`) |
| `Node<K, V>` | class | one list entry: key, value, `prev`, `next` |
| `DoublyLinkedList<K, V>` | class | owns the order: `addNode`, `removeNode`, `getLastNode` |
| capacity | plain `int` field | just a number, not an entity |

## 3. Data structure diagrams (what the data looks like in memory)

### 3.1 The two maps and the list (after `put(1,1)`, `put(2,2)`, `get(1)` with capacity 2)
```
InMemoryCache
   mp (key -> value)                 capacity = 2
   +-----+-------+
   | key | value |
   +-----+-------+
   |  1  |   1   |
   |  2  |   2   |
   +-----+-------+

LRUPolicy
   mp (key -> node in the list)
   +-----+---------+
   | key |  node   |
   +-----+---------+
   |  1  | node(1) |-----------+
   |  2  | node(2) |--------+  |
   +-----+---------+        |  |
                            |  |
   DoublyLinkedList         v  v
                                       most recent         least recent
   +------+      +---------+      +---------+      +------+
   | head |<---->| node(1) |<---->| node(2) |<---->| tail |
   |dummy |      | key=1   |      | key=2   |      |dummy |
   +------+      +---------+      +---------+      +------+
      ^ addNode puts new nodes here          getLastNode returns tail.prev
```
Why two maps? The cache's map answers `get(key)`. The policy's map finds a key's node in the list in O(1), so it can be moved. The cache never sees nodes, and the policy never sees values.

### 3.2 `put(3,3)` when full: evict the key at the back
```
Step 1: ask the policy       policy.evictKey()
Step 2: the policy takes     tail.prev  (node(2)), removes it from the list and its own map
Step 3: it returns key 2     the cache removes key 2 from its map
Step 4: store the new key    mp.put(3,3), policy.keyAccessed(3)

Before:  head <-> [1] <-> [2] <-> tail
After:   head <-> [3] <-> [1] <-> tail
```

### 3.3 Moving a node on `get` (`keyAccessed`)
```
Before get(2):   head <-> [1] <-> [2] <-> tail
                                    |
                 1) removeNode: reconnect 1.next and tail.prev around it
                 2) addNode: insert right after head

After get(2):    head <-> [2] <-> [1] <-> tail
```
`removeNode` is O(1) only because each node knows both neighbours (`prev` and `next`).

### 3.4 Dummy head and tail
```
empty list:      head <-> tail
one node:        head <-> [A] <-> tail
```
The two fake nodes mean add and remove never need an "is the list empty?" special case.

### 3.5 LFU data structure (follow-up policy)
```
counts (key -> times used)

   +-----+-------+
   |  A  |   2   |
   |  C  |   1   |
   +-----+-------+

buckets (shelves: count -> keys, oldest on the left)

   shelf 1:  [ C ]
   shelf 2:  [ A ]

minCount (sticky note: the lowest shelf that has keys)

   +---+
   | 1 |
   +---+
```
Worked example, capacity 2:

| Step | Action | Counts | Shelves (oldest first) | minCount |
|---|---|---|---|---|
| 1 | put(A) | A=1 | 1: [A] | 1 |
| 2 | get(A) | A=2 | 2: [A] (shelf 1 empty, removed) | 2 |
| 3 | put(B) | A=2, B=1 | 1: [B], 2: [A] | 1 |
| 4 | put(C), full, evict from shelf 1 = **B** | A=2, C=1 | 1: [C], 2: [A] | 1 |
| 5 | get(C) | A=2, C=2 | 2: [A, C] | 2 |
| 6 | put(D), full, tie on shelf 2, evict oldest = **A** | C=2, D=1 | 1: [D], 2: [C] | 1 |

Rules for `minCount`:
1. A new key always has count 1, so `minCount = 1`.
2. When a key leaves its shelf and that shelf was the lowest and is now empty, `minCount` goes up by 1 (the key just moved to that next shelf).
3. Eviction does not update it, because a new key is added right after and resets it to 1.
4. Ties on one shelf are broken by the `LinkedHashSet` order: the oldest key leaves first.

LRU versus LFU on one sequence (`put(A)`, `get(A)`, `get(A)`, `put(B)`, `put(C)`, capacity 2): **LRU evicts A** (touched longest ago), **LFU evicts B** (used the fewest times).

## 4. Class diagram
```mermaid
classDiagram
    class Cache~K,V~ {
        <<interface>>
        +put(K, V)
        +get(K) V
    }
    class InMemoryCache~K,V~ {
        -Map~K,V~ mp
        -int capacity
        -EvictionPolicy~K~ policy
        +InMemoryCache(int, EvictionPolicy)
        +put(K, V)
        +get(K) V
    }
    class EvictionPolicy~K~ {
        <<interface>>
        +keyAccessed(K)
        +evictKey() K
        +keyRemoved(K)
    }
    class LRUPolicy~K~ {
        -Map~K,Node~ mp
        -DoublyLinkedList list
    }
    class LFUPolicy~K~ {
        -Map~K,Integer~ counts
        -Map~Integer,LinkedHashSet~ buckets
        -int minCount
    }
    class DoublyLinkedList~K,V~ {
        -Node head
        -Node tail
        +addNode(Node)
        +removeNode(Node)
        +getLastNode() Node
    }
    class Node~K,V~ {
        K key
        V value
        Node prev
        Node next
    }
    Cache <|.. InMemoryCache
    EvictionPolicy <|.. LRUPolicy
    EvictionPolicy <|.. LFUPolicy
    InMemoryCache o-- EvictionPolicy
    LRUPolicy *-- DoublyLinkedList
    DoublyLinkedList o-- Node
```

## 5. Sequence diagrams

### `put(key, value)`
```mermaid
sequenceDiagram
    participant App
    participant Cache as InMemoryCache
    participant Policy as EvictionPolicy
    App->>Cache: put(key, value)
    alt key is new and cache is full
        Cache->>Policy: evictKey()
        Policy-->>Cache: evictedKey
        Cache->>Cache: mp.remove(evictedKey)
    end
    Cache->>Cache: mp.put(key, value)
    Cache->>Policy: keyAccessed(key)
```

### `get(key)`
```mermaid
sequenceDiagram
    participant App
    participant Cache as InMemoryCache
    participant Policy as EvictionPolicy
    App->>Cache: get(key)
    alt key missing
        Cache-->>App: null
    else key found
        Cache->>Policy: keyAccessed(key)
        Cache-->>App: value
    end
```

## 6. Design choices, patterns and principles
**HashMap plus doubly linked list.** The map gives O(1) lookup. The list keeps the usage order: most recent at the front, least recent at the back. A doubly linked list is needed because the map hands us a node in the **middle**, and removing it in O(1) needs both neighbours.

**The node stores its key.** On eviction we hold only the tail node. We need its key to delete the map entry. Without the key we would scan the whole map (O(n)).

**Dummy head and tail.** No special cases for an empty list.

**Strategy pattern.** `EvictionPolicy` is the strategy. `InMemoryCache` never decides who leaves, it asks the policy. LRU and LFU are interchangeable.

**Dependency injection.** The policy is passed through the constructor, not created inside the cache. That is what makes it swappable and testable.

**Why not `LRUCache` and `LFUCache` classes?** They work, but both would repeat the same map, capacity and update code. Strategy keeps the shared part in one place and moves only the part that varies. For two variants with no shared logic, separate classes are fine.

**SOLID**
- **S**: the cache stores values and checks capacity, the policy tracks order only, the list only links nodes.
- **O**: a new policy needs no change in `InMemoryCache`.
- **L**: any `EvictionPolicy` can replace another.
- **I**: small interfaces (`Cache` has two methods).
- **D**: the cache depends on the `EvictionPolicy` interface, not on `LRUPolicy`.

**Generics.** `<K, V>` lets one class serve any type. Java generics work only with objects (`Integer`, not `int`), and always use `Node<K, V>`, never the raw `Node`.

## 7. Thread safety
| Concern | Technique | Why |
|---|---|---|
| Two threads in `put` at once both see "full" | one lock around the whole `put` | check, evict and insert must be one atomic step |
| `get` looks like a read | the same lock around `get` | `get` reorders the list, so it is a hidden write |
| Policy map and list are not thread safe | protected by the same cache lock | one lock covers all shared state |
| `ConcurrentHashMap` alone | not enough | each call is safe, but the sequence of calls is not |

```java
@Override
public synchronized V get(K key) {
    ...
}

@Override
public synchronized void put(K key, V value) {
    ...
}
```
`synchronized` is the simplest choice. `ReentrantLock` gives more control (timeouts), and needs `unlock()` in a `finally` block. A single lock makes all threads wait in one line. To reduce that, shard the cache by key hash, each shard with its own lock.

## 8. Bugs found while building
1. Raw types (`Node`, `DoublyLinkedList`, `Cache`, `EvictionPolicy`, `new LRUPolicy()`) instead of `Node<K, V>` and so on. The compiler loses the type and `return foundNode.value` fails.
2. Dummy nodes created with `-1, -1`. The key type is not always a number, so use `null`.
3. `put` on an existing key moved the node but never updated the value.
4. `keyAccessed` called twice in the "new key, space available" branch.
5. The cache stored `Node` objects in its map after the refactor. The policy owns nodes now, so the cache stores plain values (`Map<K, V>`).
6. Evicting after the insert let the cache go above capacity for a moment. Evict first, then insert.

## 9. Follow-up interview questions
1. **Why a doubly linked list, not an array or a singly linked list?** The map gives us a node in the middle. Removing it in O(1) needs both neighbours. An array shifts items (O(n)), and a singly linked list needs a walk to find the previous node (O(n)).
2. **Why does the `Node` store the key?** On eviction we hold the tail node and must delete its entry from the map, which only understands keys. Without the key the delete is O(n).
3. **Why must `get` be locked in a multi-threaded cache?** `get` is a hidden write because it moves the node to the front. Two threads reordering together can corrupt the `prev` and `next` links. `get` and `put` share one lock.
4. **Cache is full and `put` is called with an existing key. What happens?** Nothing is evicted, because the size does not grow. The value is updated and the key becomes the most recent.
5. **How do you tell "key missing" from "value is null"?** Reject null values in `put`, or return `Optional<V>` from `get`. Optional makes "might be missing" part of the type.
6. **How do you add LFU?** Add `LFUPolicy` implementing `EvictionPolicy`. The cache does not change. Use count shelves (`Map<Integer, LinkedHashSet<K>>`) plus a `minCount` pointer, for O(1). A min heap is O(log n) and awkward to update. Break ties by least recently used.
7. **How do you add TTL?** Store `expiresAt` with each value in a `CacheEntry`, set at `put`. On `get`, if it is expired, remove it, call `policy.keyRemoved(key)` and return null (lazy expiry). Add a background sweep to free memory. Removing a key outside eviction must be reported to the policy, so both structures stay in sync.
8. **How do you test it?** Basic eviction order, `get` protects a key, update is a use, update does not grow the size, capacity 1, a missing key, and a concurrency test. Test `LRUPolicy` alone, with no cache.
9. **It runs on 10 servers, what changes?** Use a distributed cache (Redis style). Shard keys with consistent hashing for capacity, and replicate each shard for availability. Each node runs the same eviction locally. Replicas can be slightly stale.
10. **Give a 60-second summary.** Structures (map plus doubly linked list), `get` and `put` behaviour, swappable policy (Strategy, Open/Closed, dependency injection), thread safety (one lock, `get` is a hidden write, sharding), then extensions (TTL, distributed).
11. **Why two maps (the cache's and the policy's)?** The cache's map holds key to value. The policy's map holds key to list node. Keeping them apart means the cache never knows about nodes and the policy never knows about values, so policies can be swapped. The cost is some duplicated memory.
12. **Why evict before inserting?** The cache never goes above capacity, even for a moment.

## 10. Run it
```java
Cache<Integer, Integer> cache = new InMemoryCache<>(2, new LRUPolicy<>());
cache.put(1, 1);
cache.put(2, 2);
System.out.println(cache.get(1));   // 1
cache.put(3, 3);                    // evicts key 2
System.out.println(cache.get(2));   // null
cache.put(1, 100);                  // update
System.out.println(cache.get(1));   // 100
```

Switch to LFU by changing one line:
```java
Cache<String, Integer> cache = new InMemoryCache<>(2, new LFUPolicy<>());
```
