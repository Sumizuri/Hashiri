package java.util;

public class Stack<E> extends Vector<E> {
    public Stack() {
    }

    public E push(E e) {
        add(e);
        return e;
    }

    public E pop() {
        if (isEmpty()) throw new NoSuchElementException();
        return remove(size() - 1);
    }

    public E peek() {
        if (isEmpty()) throw new NoSuchElementException();
        return get(size() - 1);
    }

    public boolean empty() {
        return isEmpty();
    }
}
