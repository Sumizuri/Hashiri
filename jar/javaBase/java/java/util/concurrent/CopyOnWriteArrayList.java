package java.util.concurrent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;

public class CopyOnWriteArrayList<E> extends ArrayList<E> {
    public CopyOnWriteArrayList() {
    }

    public CopyOnWriteArrayList(Collection<? extends E> c) {
        super(c);
    }

    public Iterator<E> iterator() {
        return new ArrayList<E>(this) {
        }.listIterator();
    }

    public boolean addIfAbsent(E e) {
        return !contains(e) && add(e);
    }
}
