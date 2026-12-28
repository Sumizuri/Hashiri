package java.text;

public interface CharacterIterator extends Cloneable {
    char DONE = '\uFFFF';

    char first();

    char last();

    char current();

    char next();

    char previous();

    char setIndex(int at);

    int getBeginIndex();

    int getEndIndex();

    int getIndex();

    Object clone();
}
