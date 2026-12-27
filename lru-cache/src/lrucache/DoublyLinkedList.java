package lrucache;

public class DoublyLinkedList<K,V> {

    private Node<K,V> head;
    private Node<K,V> tail;
    public DoublyLinkedList()
    {
        this.head = new Node<>(null,null);
        this.tail = new Node<>(null,null);
        head.next = tail;
        tail.prev = head;
    }


    void removeNode(Node<K,V> node)
    {
        Node nextNode = node.next;
        Node prevNode = node.prev;
        prevNode.next = nextNode;
        nextNode.prev = prevNode;
    }

    void addNode(Node<K,V> node)
    {
        Node nextNode = head.next;
        head.next = node;
        node.next = nextNode;
        node.prev = head;
        nextNode.prev = node;
    }

    Node<K,V> getLastNode()
    {
       return tail.prev;
    }
}

