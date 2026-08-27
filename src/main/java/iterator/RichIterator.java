package iterator;

import java.util.*;
import java.util.function.*;

public interface RichIterator<A> extends Iterator<A> {
    // easy

    /**
     * @return true if there are no more elements, false otherwise
     */
    default boolean isEmpty() {
        return !hasNext();
    }

    /**
     * @return number of elements
     */
    default int length() {
        int n = 0;
        while (hasNext()) {
            next();
            n++;
        }
        return n;
    }

    /**
     * @return the last element of the iterator
     * @throws NoSuchElementException if the iterator is empty
     */
    default A last() {
        if (!hasNext()) {
            throw new NoSuchElementException();
        }
        A last = next();
        while (hasNext()) {
            last = next();
        }
        return last;
    }

    /**
     * @return the last element if not empty.
     */
    default Optional<A> lastOptional() {
        if (!hasNext()) {
            return Optional.empty();
        }
        return Optional.of(last());
    }

    /**
     * @param elem the element
     * @return the index of the element if exists, -1 otherwise
     */
    default int indexOf(A elem) {
        int i = 0;
        while (hasNext()) {
            if (Objects.equals(next(), elem)) {
                return i;
            }
            i++;
        }
        return -1;
    }

    /**
     * returns the first element fit to the given predicate
     *
     * @param f the predicate
     * @return Optional.of(A) if exists, empty() otherwise.
     */
    default Optional<A> find(Predicate<? super A> f) {
        while (hasNext()) {
            A a = next();
            if (f.test(a)) {
                return Optional.of(a);
            }
        }
        return Optional.empty();
    }

    /**
     * @return Optional.of(next) if exists or empty() otherwise
     */
    default Optional<A> nextOptional() {
        if (!hasNext()) {
            return Optional.empty();
        }
        return Optional.of(next());
    }

    /**
     * executes the given Consumer on all the elements
     *
     * @param f the Consumer
     */
    default void foreach(Consumer<? super A> f) {
        while (hasNext()) {
            f.accept(next());
        }
    }

    /**
     * @param elem checks if the iterator has the element
     * @return true if exists, false otherwise
     */
    default boolean contains(A elem) {
        return indexOf(elem) != -1;
    }

    /**
     * Converts the iterator to a collection using the collection factory
     *
     * @param collectionFactory a supplier that creates a new instance of the collection
     * @param <C>               the type of the collection to return
     *                          e.g.
     *                          RichIterator.apply(1,2,3,2,4,5).toCollection(HashSet::new) // HashSet(1,2,3,4,5)
     *                          RichIterator.apply(1,2,3,2,4,5).toCollection(LinkedList::new) // LinkedList(1,2,3,2,4,5)
     * @return the collection
     */
    default <C extends Collection<A>> C toCollection(Supplier<C> collectionFactory) {
        C collection = collectionFactory.get();
        foreach(collection::add);
        return collection;
    }

    /**
     * @return a list built from the iterator's elements
     */
    default List<A> toList() {
        return toCollection(ArrayList::new);
    }

    /**
     * @return a set built from the iterator's elements
     */
    default Set<A> toSet() {
        return toCollection(HashSet::new);
    }

    /**
     * @param that other iterator
     * @return true if this and that have the same elements in the same order
     */
    default boolean sameElements(Iterator<A> that) {
        while (hasNext() && that.hasNext()) {
            if (!Objects.equals(next(), that.next())) {
                return false;
            }
        }
        return !hasNext() && !that.hasNext();
    }

    // hard

    /**
     * builds an iterator with only the given element
     *
     * @param elem the element
     * @param <A>  the type
     * @return an iterator that contains only this element
     */
    static <A> RichIterator<A> pure(A elem) {
        return from(Collections.singletonList(elem));
    }

    /**
     * finds the maximum element based on the given comparator
     *
     * @param comparator the comparator
     * @return the maximum element
     * @throws NoSuchElementException if the iterator is empty
     */
    default A max(Comparator<? super A> comparator) {
        if (!hasNext()) {
            throw new NoSuchElementException();
        }
        A max = next();
        while (hasNext()) {
            A a = next();
            if (comparator.compare(a, max) > 0) {
                max = a;
            }
        }
        return max;
    }

    /**
     * finds the minimum element based on the given comparator
     *
     * @param comparator the comparator
     * @return the minimum element
     * @throws NoSuchElementException if the iterator is empty
     */
    default A min(Comparator<? super A> comparator) {
        if (!hasNext()) {
            throw new NoSuchElementException();
        }
        A min = next();
        while (hasNext()) {
            A a = next();
            if (comparator.compare(a, min) < 0) {
                min = a;
            }
        }
        return min;
    }

    /**
     * converts the iterator to new one after the mapping function
     *
     * @param f   the function
     * @param <B> the new type
     * @return a new Iterator.
     */
    default <B> RichIterator<B> map(Function<? super A, ? extends B> f) {
        final Iterator<A> self = this;
        return from(new Iterator<B>() {
            @Override
            public boolean hasNext() {
                return self.hasNext();
            }

            @Override
            public B next() {
                return f.apply(self.next());
            }
        });
    }

    /**
     * @param f the function to apply on each element.
     * @return an iterator with the method applied on all the elements
     * e.g.
     * Iterator itr = Iterator(1,2,3).tapEach(System.out::print).foreach(System.out::print)
     * output (printed): 112233
     */
    default RichIterator<A> tapEach(Consumer<? super A> f) {
        final Iterator<A> self = this;
        return from(new Iterator<A>() {
            @Override
            public boolean hasNext() {
                return self.hasNext();
            }

            @Override
            public A next() {
                A a = self.next();
                f.accept(a);
                return a;
            }
        });
    }

    /**
     * reducing the elements to one according to the given function
     *
     * @param acc accumulate function (first element is the total, second element is the iterated element)
     * @return the reduced element.
     * @throws NoSuchElementException when the iterator is empty
     * e.g.
     * RichIterator.apply(1,2,3).reduce((total, a) -> total + a) // 6
     * RichIterator.empty().reduce((total, a) -> null) // throws NoSuchElementException
     * RichIterator.apply(1).reduce((total, a) -> total + a) // 1
     */
    default A reduce(BiFunction<? super A, ? super A, ? extends A> acc) {
        if (!hasNext()) {
            throw new NoSuchElementException();
        }
        return foldLeft(next(), acc);
    }

    /**
     * same as reduce but return Optional of result if exists or empty() if not.
     *
     * @param acc // see reduce.
     * @return // see reduce
     */
    default Optional<A> reduceOptional(BiFunction<? super A, ? super A, ? extends A> acc) {
        if (!hasNext()) {
            return Optional.empty();
        }
        return Optional.of(reduce(acc));
    }

    /**
     * Creates a String from the iterator.
     *
     * @param prefix    Start of the string
     * @param delimiter delimiter between elements
     * @param suffix    end of the string
     * @return a string containing all the elments in the iterator.
     * @implNote use previous functions to solve.
     * e.g.
     * RichIterator(1,2,3,4,5).mkString("[", ";","]") // [1;2;3;4;5]
     * RichIterator(1).mkString("[", ";","]") // [1]
     * RichIterator().mkString("[", ";","]") // []
     */
    default String mkString(String prefix, String delimiter, String suffix) {
        return prefix + map(String::valueOf).reduceOptional((a, b) -> a + delimiter + b).orElse("") + suffix;
    }

    /**
     * Creates a String from the iterator that starts with "RichIterator("
     * and the elements are separated by ',' and ends with ')'
     * e.g.
     * RichIterator.apply(1,2,3,4,5).mkString() // RichIterator(1,2,3,4,5)
     * RichIterator.empty().mkString() // RichIterator()
     *
     * @return a String
     */
    default String mkString() {
        return mkString("RichIterator(", ",", ")");
    }

    /**
     * adding the element at the end of the iterator
     *
     * @param elem the element
     * @return an iterator with the element appended
     * e.g.
     * RichIterator.apply(1,2,3,4).append(5) // 1,2,3,4,5
     */
    default RichIterator<A> append(A elem) {
        return appendAll(pure(elem));
    }

    /**
     * same as append but with iterator
     *
     * @param elems the element
     * @return an iterator with the elements appended
     * e.g.
     * RichIterator.apply(1,2,3,4).appendAll(Arrays.asList(5,6,7,8)) // 1,2,3,4,5,6,7,8
     */
    default RichIterator<A> appendAll(Iterator<A> elems) {
        final Iterator<A> self = this;
        return from(new Iterator<A>() {
            @Override
            public boolean hasNext() {
                return self.hasNext() || elems.hasNext();
            }

            @Override
            public A next() {
                if (self.hasNext()) {
                    return self.next();
                }
                return elems.next();
            }
        });
    }

    /**
     * adding the element at the start of the iterator
     *
     * @param elem the element
     * @return an iterator with the element prepended
     * e.g.
     * RichIterator.apply(1,2,3,4).prepend(0) // 0,1,2,3,4
     */
    default RichIterator<A> prepend(A elem) {
        return prependAll(pure(elem));
    }

    /**
     * same as prepend but with iterator
     *
     * @param elems the element
     * @return an iterator with the elements prepended
     * e.g.
     * RichIterator.apply(4,5,6,7).prependAll(Arrays.asList(1,2,3)) // 1,2,3,4,5,6,7
     */
    default RichIterator<A> prependAll(Iterator<A> elems) {
        final Iterator<A> self = this;
        return from(new Iterator<A>() {
            @Override
            public boolean hasNext() {
                return elems.hasNext() || self.hasNext();
            }

            @Override
            public A next() {
                if (elems.hasNext()) {
                    return elems.next();
                }
                return self.next();
            }
        });
    }

    /**
     * removes the first n elements of the iterator
     *
     * @param n the number to drop
     * @return the iterator without the first n elements or empty iterator if (n >= length)
     * e.g.
     * RichIterator.apply(1,2,3,4,5,1,2,3,4,5).drop(2) // 3,4,5,1,2,3,4,5
     * RichIterator.apply(1,2,3,4,5,1,2,3,4,5).drop(20) // empty()
     */
    default RichIterator<A> drop(int n) {
        final Iterator<A> self = this;
        return from(new Iterator<A>() {
            int remaining = n;

            private void skip() {
                while (remaining > 0 && self.hasNext()) {
                    self.next();
                    remaining--;
                }
            }

            @Override
            public boolean hasNext() {
                skip();
                return self.hasNext();
            }

            @Override
            public A next() {
                skip();
                return self.next();
            }
        });
    }

    /**
     * takes only the first n elements
     *
     * @param n number of elements
     * @return an Iterator that has the first n elements (or less)
     * e.g.
     * RichIterator.apply(1,2,3,4,5,1,2,3,4,5).take(2) // 1,2
     * RichIterator.apply(1,2,3,4,5).take(20) // 1,2,3,4,5
     */
    default RichIterator<A> take(int n) {
        final Iterator<A> self = this;
        return from(new Iterator<A>() {
            int left = n;

            @Override
            public boolean hasNext() {
                return left > 0 && self.hasNext();
            }

            @Override
            public A next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                left--;
                return self.next();
            }
        });
    }

    /**
     * "sums" the elements on the iterator from left to right
     *
     * @param zero the first element usually neutral
     * @param acc  accumulate function
     * @param <B>  new type
     * @return the accumulated result
     * e.g.
     * RichIterator.apply(1,2,3,4,5).foldLeft(0, (x,y) -> x + y) // 15
     * RichIterator.apply("a","b","c","d").foldLeft("", (x,y) -> x + y) // "abcd"
     * empty().foldLeft(0, (x,y) -> x + y) // 0
     */
    default <B> B foldLeft(B zero, BiFunction<? super B, ? super A, ? extends B> acc) {
        B result = zero;
        while (hasNext()) {
            result = acc.apply(result, next());
        }
        return result;
    }

    /**
     * "sums" the elements on the iterator from left to right
     * but the result is an iterator where each element
     * presents the "sum" of all elements till it.
     * <p>
     * e.g.
     * Iterator(1,2,3,4,5).scanLeft(0, Integer::sum) // Iterator(0,1,3,6,10,15)
     */
    default <B> RichIterator<B> scanLeft(B zero, BiFunction<? super B, ? super A, ? extends B> acc) {
        final Iterator<A> self = this;
        return from(new Iterator<B>() {
            B current = zero;
            boolean started = false;

            @Override
            public boolean hasNext() {
                return !started || self.hasNext();
            }

            @Override
            public B next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                if (!started) {
                    started = true;
                    return current;
                }
                current = acc.apply(current, self.next());
                return current;
            }
        });
    }

    /**
     * generates a serial of elements that every element leads to the next one.
     * <p>
     * for example
     * Iterator itr = RichIterator.iterate(0, x -> x + 1)
     * itr.next() // 0
     * itr.next() // 1
     * itr.next() // 2
     * itr.next() // 3
     *
     * @param first    the first element
     * @param progress the progress function
     * @param <A>      the type
     * @return an iterator
     */
    static <A> RichIterator<A> iterate(A first, Function<? super A, ? extends A> progress) {
        return from(new Iterator<A>() {
            A current = first;
            boolean started = false;

            @Override
            public boolean hasNext() {
                return true;
            }

            @Override
            public A next() {
                if (!started) {
                    started = true;
                    return current;
                }
                current = progress.apply(current);
                return current;
            }
        });
    }

    /**
     * creates a pair based iterator over, the left element comes from this and the right comes from that
     * <p>
     * for example:
     * RichIterator(1,2,3).zip(RichIterator.apply("a","b","c","d")) // RichIterator((1,"a"), (2,"b"), (3,"c"))
     *
     * @param that the other
     * @param <B>  the other type
     * @return zipped iterator
     */
    default <B> RichIterator<Pair<A, B>> zip(Iterator<B> that) {
        final Iterator<A> self = this;
        return from(new Iterator<Pair<A, B>>() {
            @Override
            public boolean hasNext() {
                return self.hasNext() && that.hasNext();
            }

            @Override
            public Pair<A, B> next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                return Pair.apply(self.next(), that.next());
            }
        });
    }

    /**
     * zips the current iterator with indices
     * <p>
     * for example:
     * RichIterator(1,2,3).zipWithIndex() // RichIterator((1,0), (2,1), (3,2))
     *
     * @return the zipped iterator
     */
    default RichIterator<Pair<A, Integer>> zipWithIndex() {
        return zip(iterate(0, i -> i + 1));
    }

    /**
     * Converts the given iterator to map
     *
     * @param asPair a function that converts the elements to pair
     * @param <K>    key type
     * @param <V>    value type
     * @return a map
     */
    default <K, V> Map<K, V> toMap(Function<? super A, ? extends Pair<K, V>> asPair) {
        Map<K, V> map = new HashMap<>();
        foreach(a -> {
            Pair<K, V> pair = asPair.apply(a);
            map.put(pair._1, pair._2);
        });
        return map;
    }

    // very hard

    /**
     * takes elements while the predicate returns true
     *
     * @param predicate the predicate
     * @return the first elements that fulfill the predicate
     * e.g.
     * RichIterator.apply(1,2,3,4,5,1,2,3,4,5).takeWhile(x -> x <= 3) // 1,2,3
     */
    default RichIterator<A> takeWhile(Predicate<? super A> predicate) {
        final Iterator<A> self = this;
        return from(new Iterator<A>() {
            A buffered;
            boolean hasBuffered = false;
            boolean done = false;

            @Override
            public boolean hasNext() {
                if (done) {
                    return false;
                }
                if (hasBuffered) {
                    return true;
                }
                if (!self.hasNext()) {
                    done = true;
                    return false;
                }
                A a = self.next();
                if (predicate.test(a)) {
                    buffered = a;
                    hasBuffered = true;
                    return true;
                }
                done = true;
                return false;
            }

            @Override
            public A next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                hasBuffered = false;
                return buffered;
            }
        });
    }

    /**
     * takes elements until the predicate returns true
     *
     * @param predicate the predicate
     * @return the first elements that not fulfill the predicate
     * e.g.
     * RichIterator.apply(1,2,3,4,5,1,2,3,4,5).takeUntil(x -> x > 3) // 1,2,3
     */
    default RichIterator<A> takeUntil(Predicate<? super A> predicate) {
        return takeWhile(predicate.negate());
    }

    /**
     * drops elements while the predicate returns true
     *
     * @param predicate the predicate
     * @return removes the first elements that fulfill the predicate
     * e.g.
     * RichIterator.apply(1,2,3,4,5,1,2,3,4,5).dropWhile(x -> x <= 3) // 4,5,1,2,3,4,5
     */
    default RichIterator<A> dropWhile(Predicate<? super A> predicate) {
        final Iterator<A> self = this;
        return from(new Iterator<A>() {
            boolean skipped = false;
            boolean hasBuffered = false;
            A buffered;

            private void skip() {
                if (skipped) {
                    return;
                }
                skipped = true;
                while (self.hasNext()) {
                    A a = self.next();
                    if (!predicate.test(a)) {
                        buffered = a;
                        hasBuffered = true;
                        return;
                    }
                }
            }

            @Override
            public boolean hasNext() {
                skip();
                return hasBuffered || self.hasNext();
            }

            @Override
            public A next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                if (hasBuffered) {
                    hasBuffered = false;
                    return buffered;
                }
                return self.next();
            }
        });
    }

    /**
     * drops elements until the predicate returns true
     *
     * @param predicate the predicate
     * @return removes the first elements that not fulfill the predicate
     * e.g.
     * RichIterator.apply(1,2,3,4,5,1,2,3,4,5).dropUntil(x -> x >= 3) // 4,5,1,2,3,4,5
     */
    default RichIterator<A> dropUntil(Predicate<? super A> predicate) {
        return dropWhile(predicate.negate());
    }

    /**
     * extends the iterator to supply a method that yields the first element without moving to the next element.
     * <p>
     * for example:
     * BuffedIterator itr = RichIterator.apply(1,2,3,4).buffed()
     * <p>
     * itr.head() // 1
     * itr.head() // 1
     * itr.head() // 1
     * itr.next() // 1
     * itr.head() // 2
     * itr.next() // 2
     *
     * @return the iterator
     */
    default BufferedIterator<A> buffered() {
        final Iterator<A> self = this;
        return new BufferedIterator<A>() {
            private A head;
            private boolean hasHead = false;

            private void fill() {
                if (!hasHead && self.hasNext()) {
                    head = self.next();
                    hasHead = true;
                }
            }

            @Override
            public A head() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                return head;
            }

            @Override
            public Optional<A> headOptional() {
                if (!hasNext()) {
                    return Optional.empty();
                }
                return Optional.of(head());
            }

            @Override
            public boolean hasNext() {
                fill();
                return hasHead;
            }

            @Override
            public A next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                hasHead = false;
                A result = head;
                head = null;
                return result;
            }
        };
    }

    /**
     * distinct the elements in the iterator using equals() method.
     *
     * @return an iterator with distinct values
     * e.g. Iterator(1,2,3,3,2,1,4).distinct() // Iterator(1,2,3,4)
     */
    default RichIterator<A> distinct() {
        Set<A> seen = new HashSet<>();
        return filter(seen::add);
    }

    /**
     * converts every element to Iterator and then flat them to single iterator
     * <p>
     * for example:
     * RichIterator.apply(1,2,3).flatMap(i -> RichIterator.apply(i,i,i)) // RichIterator(1,1,1,2,2,2,3,3,3)
     * RichIterator.apply(1,2,3).flatMap(i -> RichIterator.empty()) // RichIterator.empty()
     *
     * @param f   the function
     * @param <B> the type
     * @return the iterator
     */
    default <B> RichIterator<B> flatMap(Function<? super A, ? extends Iterator<B>> f) {
        final Iterator<A> self = this;
        return from(new Iterator<B>() {
            Iterator<B> current = Collections.emptyIterator();

            @Override
            public boolean hasNext() {
                while (!current.hasNext() && self.hasNext()) {
                    current = f.apply(self.next());
                    if (current == null) {
                        current = Collections.emptyIterator();
                    }
                }
                return current.hasNext();
            }

            @Override
            public B next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                return current.next();
            }
        });
    }

    /**
     * return an iterator with only the elements fit the iterator
     * <p>
     * for example
     * RichIterator itr = RichIterator.from(1,2,3,4,5,6,7,8)
     * itr.filter(x -> x % 2 == 0) // RichIterator(2,4,6,8)
     * itr.filter(x -> x > 10) // RichIterator.empty()
     *
     * @param f the predicate
     * @return an iterator
     */
    default RichIterator<A> filter(Predicate<? super A> f) {
        final Iterator<A> self = this;
        return from(new Iterator<A>() {
            A buffered;
            boolean hasBuffered = false;

            @Override
            public boolean hasNext() {
                if (hasBuffered) {
                    return true;
                }
                while (self.hasNext()) {
                    A a = self.next();
                    if (f.test(a)) {
                        buffered = a;
                        hasBuffered = true;
                        return true;
                    }
                }
                return false;
            }

            @Override
            public A next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                hasBuffered = false;
                return buffered;
            }
        });
    }

    // end

    @SuppressWarnings("rawtypes")
    RichIterator EMPTY = EmptyIterator.instance;

    /**
     * creates RichIterator based on the given elements
     *
     * @param elements the elements
     * @param <A>      the type
     * @return the iterator
     */
    @SafeVarargs
    static <A> RichIterator<A> apply(A... elements) {
        return RichIterator.from(Arrays.stream(elements).iterator());
    }

    /**
     * Creates RichIterator based on the given Iterable
     *
     * @param that the iterable
     * @param <A>  the type
     * @return the iterator
     */
    static <A> RichIterator<A> from(Iterable<A> that) {
        return from(that.iterator());
    }

    /**
     * Extends the given iterator
     *
     * @param that the iterator
     * @param <A>  the type
     * @return the given iterator but better.
     */
    static <A> RichIterator<A> from(Iterator<A> that) {
        return new Wrapper<>(that);
    }

    @SuppressWarnings("unchecked")
    static <A> RichIterator<A> empty() {
        return EMPTY;
    }

}
