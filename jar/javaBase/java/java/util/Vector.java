package java.util;

public class Vector<E> extends ArrayList<E> {
    public Vector() {
    }

    public void addElement(E e) {
        add(e);
    }

    public E elementAt(int index) {
        return get(index);
    }
}
