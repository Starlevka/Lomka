/*
 * This file is part of Lomka (https://github.com/Starlevka/Lomka)
 * Copyright (C) 2026 Starlev (a.k.a. Starlevka) and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, version 3 of the License only.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package lomka.starl.common.audio;

import java.util.Comparator;
import java.util.Iterator;
import java.util.Optional;
import java.util.Spliterator;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BinaryOperator;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;
import java.util.stream.Collector;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;

/** Zero-allocation no-op {@link Stream} singleton so skipped stream pipelines never return {@code null}. */
public final class EmptyStream<T> implements Stream<T> {

    private static final EmptyStream<Object> INSTANCE = new EmptyStream<>();

    private EmptyStream() {}

    @SuppressWarnings("unchecked")
    public static <T> Stream<T> instance() {
        return (Stream<T>) INSTANCE;
    }

    @Override public Stream<T> filter(Predicate<? super T> predicate) { return this; }
    @Override @SuppressWarnings("unchecked") public <R> Stream<R> map(Function<? super T, ? extends R> mapper) { return (Stream<R>) this; }
    @Override public IntStream mapToInt(ToIntFunction<? super T> mapper) { return IntStream.empty(); }
    @Override public LongStream mapToLong(ToLongFunction<? super T> mapper) { return LongStream.empty(); }
    @Override public DoubleStream mapToDouble(ToDoubleFunction<? super T> mapper) { return DoubleStream.empty(); }
    @Override @SuppressWarnings("unchecked") public <R> Stream<R> flatMap(Function<? super T, ? extends Stream<? extends R>> mapper) { return (Stream<R>) this; }
    @Override public IntStream flatMapToInt(Function<? super T, ? extends IntStream> mapper) { return IntStream.empty(); }
    @Override public LongStream flatMapToLong(Function<? super T, ? extends LongStream> mapper) { return LongStream.empty(); }
    @Override public DoubleStream flatMapToDouble(Function<? super T, ? extends DoubleStream> mapper) { return DoubleStream.empty(); }
    @Override public Stream<T> distinct() { return this; }
    @Override public Stream<T> sorted() { return this; }
    @Override public Stream<T> sorted(Comparator<? super T> comparator) { return this; }
    @Override public Stream<T> peek(Consumer<? super T> action) { return this; }
    @Override public Stream<T> limit(long maxSize) { return this; }
    @Override public Stream<T> skip(long n) { return this; }
    @Override public void forEach(Consumer<? super T> action) {}
    @Override public void forEachOrdered(Consumer<? super T> action) {}
    @Override public Object[] toArray() { return Stream.<T>empty().toArray(); }
    @Override public <A> A[] toArray(IntFunction<A[]> generator) { return generator.apply(0); }
    @Override public T reduce(T identity, BinaryOperator<T> accumulator) { return identity; }
    @Override public Optional<T> reduce(BinaryOperator<T> accumulator) { return Optional.empty(); }
    @Override public <U> U reduce(U identity, BiFunction<U, ? super T, U> accumulator, BinaryOperator<U> combiner) { return identity; }
    @Override public <R> R collect(Supplier<R> supplier, BiConsumer<R, ? super T> accumulator, BiConsumer<R, R> combiner) { return supplier.get(); }
    @Override public <R, A> R collect(Collector<? super T, A, R> collector) { return Stream.<T>empty().collect(collector); }
    @Override public Optional<T> min(Comparator<? super T> comparator) { return Optional.empty(); }
    @Override public Optional<T> max(Comparator<? super T> comparator) { return Optional.empty(); }
    @Override public long count() { return 0L; }
    @Override public boolean anyMatch(Predicate<? super T> predicate) { return false; }
    @Override public boolean allMatch(Predicate<? super T> predicate) { return true; }
    @Override public boolean noneMatch(Predicate<? super T> predicate) { return true; }
    @Override public Optional<T> findFirst() { return Optional.empty(); }
    @Override public Optional<T> findAny() { return Optional.empty(); }
    @Override public Iterator<T> iterator() { return Stream.<T>empty().iterator(); }
    @Override public Spliterator<T> spliterator() { return Stream.<T>empty().spliterator(); }
    @Override public boolean isParallel() { return false; }
    @Override public Stream<T> sequential() { return this; }
    @Override public Stream<T> parallel() { return this; }
    @Override public Stream<T> unordered() { return this; }
    @Override public Stream<T> onClose(Runnable closeHandler) { return this; }
    @Override public void close() {}
}
