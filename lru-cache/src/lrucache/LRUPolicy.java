package lrucache;

import java.util.HashMap;
import java.util.Map;

public class LRUPolicy<K> implements EvictionPolicy<K>{
    private Map<K, Node<K,K>> mp = new HashMap<>();
    private DoublyLinkedList<K,K> list = new DoublyLinkedList<>();

    @Override
    public void keyAccessed(K key)
    {
        if(mp.containsKey(key)) {
            Node<K, K> foundNode = mp.get(key);
            list.removeNode(foundNode);
            list.addNode(foundNode);
        }
        else
        {
            Node<K,K> newNode = new Node<>(key,key);
            list.addNode(newNode);
            mp.put(key,newNode);
        }
    }

    @Override
    public K evictKey()
    {
        Node<K,K> lastNode =  list.getLastNode();
        list.removeNode(lastNode);
        mp.remove(lastNode.key);
        return lastNode.key;
    }
    @Override
    public void keyRemoved(K key)
    {

    }

}
