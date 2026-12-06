package ceri.common.stream;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.PrimitiveIterator;
import java.util.Spliterator;
import org.junit.jupiter.api.Test;
import ceri.common.array.Array;
import ceri.common.collect.Immutable;
import ceri.common.except.ExceptionAdapter;
import ceri.common.function.Excepts;
import ceri.common.function.Functions;
import ceri.common.test.Assert;
import ceri.common.test.Captor;
import ceri.common.test.TestCollection;
import ceri.common.text.Joiner;

public class DoubleStreamBehavior {
	private static final List<Double> nullList = null;
	private static final List<Double> emptyList = Immutable.list();
	private static final List<Double> list = Immutable.listOf(-1.0, 0.0, 1.0);
	private static final PrimitiveIterator.OfDouble nullIterator = null;
	private static final Spliterator.OfDouble nullSpliterator = null;
	private static final java.util.stream.DoubleStream nullStream = null;
	private static final double[] nullArray = null;
	private static final double[] emptyArray = Array.DOUBLE.empty;
	private static final double[] array = { -1, 0, 1 };
	private static final Stream.ExAdapter<IOException> adapter =
		e -> (e instanceof UncheckedIOException uie) ? uie.getCause() : null;

	private static java.util.stream.DoubleStream doubleStream(double... values) {
		return java.util.stream.DoubleStream.of(values);
	}

	private static PrimitiveIterator.OfDouble iterator(double... values) {
		return doubleStream(values).iterator();
	}

	private static Spliterator.OfDouble spliterator(double... values) {
		return doubleStream(values).spliterator();
	}

	private static class Rt {
		private static final DoubleStream.Rt empty = DoubleStream.Rt.EMPTY;
		private static final Functions.DoublePredicate no = _ -> false;
		private static final Functions.DoublePredicate yes = _ -> true;
		private static final Functions.DoublePredicate pred = i -> i >= 0;
		private static final Functions.DoubleOperator op = i -> -i;
		private static final Functions.DoubleToIntFunction intFn = i -> (int) -i;
		private static final Functions.DoubleToLongFunction longFn = i -> (long) -i;
		private static final Functions.DoubleFunction<Object> objFn = String::valueOf;
		private static final Functions.DoubleFunction<DoubleStream.Rt> flatFn =
			i -> Rt.of(-i, 0, i);

		private Rt() {}

		@SafeVarargs
		private static DoubleStream.Rt of(double... values) {
			return DoubleStream.of(values);
		}

		private static DoubleStream.Rt stream() {
			return of(-1, 0, 1);
		}
	}

	private static class Ex {
		private static final DoubleStream.Ex<IOException> empty = DoubleStream.Ex.empty();
		private static final Excepts.DoublePredicate<IOException> no = _ -> false;
		private static final Excepts.DoublePredicate<IOException> yes = _ -> true;
		private static final Excepts.DoublePredicate<IOException> pred = i -> i >= 0;
		private static final Excepts.DoubleOperator<IOException> op = i -> -i;
		private static final Excepts.DoubleToIntFunction<IOException> intFn = i -> (int) -i;
		private static final Excepts.DoubleToLongFunction<IOException> longFn = i -> (long) -i;
		private static final Excepts.DoubleFunction<IOException, Object> objFn = String::valueOf;
		private static final Excepts.DoubleFunction<IOException, DoubleStream.Ex<IOException>> flatFn =
			i -> Ex.of(-i, 0, i);

		private Ex() {}

		@SafeVarargs
		private static DoubleStream.Ex<IOException> of(double... values) {
			return DoubleStream.of(values).ex();
		}

		private static DoubleStream.Ex<IOException> stream() {
			return of(-1, 0, 1);
		}

		private static DoubleStream.Ex<IOException> io() {
			return Rt.stream().filterEx(i -> {
				if (i == 0) throw new IOException();
				return true;
			});
		}
	}

	@Test
	public void testEmpty() throws IOException {
		Assert.stream(Rt.empty);
		Assert.stream(Ex.empty);
		Assert.same(DoubleStream.Ex.empty(), DoubleStream.Ex.empty());
	}

	@Test
	public void testOf() {
		Assert.stream(DoubleStream.of(nullArray));
		Assert.stream(DoubleStream.of(emptyArray));
		Assert.stream(DoubleStream.of(array), -1, 0, 1);
		Assert.stream(DoubleStream.of(nullArray, 1));
		Assert.stream(DoubleStream.of(emptyArray, 1));
		Assert.stream(DoubleStream.of(array, 1), 0, 1);
	}

	@Test
	public void testSegment() {
		Assert.stream(DoubleStream.segment(0));
		Assert.stream(DoubleStream.segment(1), 0.0);
		Assert.stream(DoubleStream.segment(2), 0.0, 1.0);
		Assert.stream(DoubleStream.segment(3), 0.0, 0.5, 1.0);
		Assert.stream(DoubleStream.segment(5), 0.0, 0.25, 0.5, 0.75, 1.0);
	}

	@Test
	public void testFrom() throws IOException {
		Assert.stream(DoubleStream.from(nullList));
		Assert.stream(DoubleStream.from(emptyList));
		Assert.stream(DoubleStream.from(list), -1, 0, 1);
		Assert.stream(DoubleStream.from(nullIterator));
		Assert.stream(DoubleStream.from(iterator()));
		Assert.stream(DoubleStream.from(iterator(-1, 0, 1)), -1, 0, 1);
		Assert.stream(DoubleStream.from(nullStream));
		Assert.stream(DoubleStream.from(doubleStream()));
		Assert.stream(DoubleStream.from(doubleStream(-1, 0, 1)), -1, 0, 1);
		Assert.stream(DoubleStream.from(nullSpliterator));
		Assert.stream(DoubleStream.from(spliterator()));
		Assert.stream(DoubleStream.from(spliterator(-1, 0, 1)), -1, 0, 1);
		Assert.stream(DoubleStream.from(nullList, adapter));
		Assert.stream(DoubleStream.from(emptyList, adapter));
		Assert.stream(DoubleStream.from(nullIterator, adapter));
		Assert.stream(DoubleStream.from(iterator(), adapter));
		Assert.stream(DoubleStream.from(iterator(-1, 0, 1), adapter), -1, 0, 1);
		Assert.stream(DoubleStream.from(nullStream, adapter));
		Assert.stream(DoubleStream.from(doubleStream(), adapter));
		Assert.stream(DoubleStream.from(nullSpliterator, adapter));
		Assert.stream(DoubleStream.from(spliterator(), adapter));
	}

	@Test
	public void testIteratorExceptionAdapter() throws IOException {
		var uie = new UncheckedIOException(new IOException("test"));
		var ise = new IllegalStateException("test");
		var iterator = TestCollection.doubleIterator(1, 2, 3);
		iterator.next.set(ise, uie, null);
		var stream = DoubleStream.<IOException>from(iterator, null);
		Assert.thrown(IllegalStateException.class, stream::next);
		Assert.thrown(UncheckedIOException.class, stream::next);
		Assert.stream(stream, 1, 2, 3);
		iterator = TestCollection.doubleIterator(1, 2, 3);
		iterator.next.set(ise, uie, null);
		stream = DoubleStream.from(iterator,
			e -> (e instanceof UncheckedIOException u) ? u.getCause() : null);
		Assert.thrown(IllegalStateException.class, stream::next);
		Assert.thrown(IOException.class, stream::next);
		Assert.stream(stream, 1, 2, 3);
	}

	@Test
	public void testSpliteratorExceptionAdapter() throws IOException {
		var uie = new UncheckedIOException(new IOException("test"));
		var ise = new IllegalStateException("test");
		var spliterator = TestCollection.doubleSpliterator(1, 2, 3);
		spliterator.tryAdvance.set(ise, uie, null);
		var stream = DoubleStream.<IOException>from(spliterator, null);
		Assert.thrown(IllegalStateException.class, stream::next);
		Assert.thrown(UncheckedIOException.class, stream::next);
		Assert.stream(stream, 1, 2, 3);
		spliterator = TestCollection.doubleSpliterator(1, 2, 3);
		spliterator.tryAdvance.set(ise, uie, null);
		stream = DoubleStream.from(spliterator,
			e -> (e instanceof UncheckedIOException u) ? u.getCause() : null);
		Assert.thrown(IllegalStateException.class, stream::next);
		Assert.thrown(IOException.class, stream::next);
		Assert.stream(stream, 1, 2, 3);
	}

	@Test
	public void testMerge() throws IOException {
		Assert.stream(DoubleStream.merge(new DoubleStream.Rt[0]));
		Assert.stream(DoubleStream.merge((DoubleStream.Rt[]) null));
		Assert.stream(DoubleStream.merge(Rt.of(1, 2), Rt.empty, Rt.of(3), null), 1, 2, 3);
		Assert.stream(DoubleStream.merge((DoubleStream.Ex<IOException>[]) null));
		Assert.stream(DoubleStream.merge(Ex.of(1, 2), Ex.empty, Ex.of(3), null), 1, 2, 3);
	}

	@Test
	public void shouldAdaptForExceptions() throws Exception {
		Assert.stream(Rt.empty.ex());
		Assert.stream(Rt.empty.ex(ExceptionAdapter.io));
		Assert.stream(Rt.of(1, 2, 3).ex(), 1, 2, 3);
		Assert.stream(Rt.of(1, 2, 3).ex(null), 1, 2, 3);
		Assert.stream(Rt.of(1, 2, 3).ex(ExceptionAdapter.io), 1, 2, 3);
		Assert.stream(Ex.empty.ex(ExceptionAdapter.io));
		Assert.stream(Ex.of(1, 2, 3).ex(null));
		Assert.stream(Ex.of(1, 2, 3).ex(ExceptionAdapter.runtime), 1, 2, 3);
	}

	@Test
	public void shouldWrapExceptions() {
		Assert.stream(Rt.empty.runtime());
		Assert.stream(Rt.stream().runtime(), -1, 0, 1);
		Assert.stream(Ex.empty.runtime());
		Assert.stream(Ex.stream().runtime(), -1, 0, 1);
		Assert.runtime(() -> Ex.io().runtime().toArray());
	}

	@Test
	public void shouldFilterElements() throws Exception {
		Assert.stream(Rt.empty.filter(null));
		Assert.stream(Rt.empty.filterEx(null));
		Assert.stream(Rt.empty.filter(Rt.pred));
		Assert.stream(Rt.empty.filterEx(Rt.pred));
		Assert.stream(Rt.stream().filter(null), -1, 0, 1);
		Assert.stream(Rt.stream().filterEx(null), -1, 0, 1);
		Assert.stream(Rt.stream().filter(Rt.no));
		Assert.stream(Rt.stream().filter(Rt.yes), -1, 0, 1);
		Assert.stream(Rt.stream().filter(Rt.pred), 0, 1);
		Assert.stream(Rt.stream().filterEx(Ex.pred), 0, 1);
		Assert.stream(Ex.empty.filter(null));
		Assert.stream(Ex.empty.filterRt(null));
		Assert.stream(Ex.empty.filter(Ex.pred));
		Assert.stream(Ex.empty.filterRt(Rt.pred));
		Assert.stream(Ex.stream().filter(null), -1, 0, 1);
		Assert.stream(Ex.stream().filterRt(null), -1, 0, 1);
		Assert.stream(Ex.stream().filter(Ex.no));
		Assert.stream(Ex.stream().filter(Ex.yes), -1, 0, 1);
		Assert.stream(Ex.stream().filter(Ex.pred), 0, 1);
		Assert.stream(Ex.stream().filterRt(Rt.pred), 0, 1);
	}

	@Test
	public void shouldMatchAny() throws IOException {
		Assert.equal(Rt.empty.anyMatch(null), false);
		Assert.equal(Rt.empty.anyMatch(Rt.no), false);
		Assert.equal(Rt.empty.anyMatch(Rt.yes), false);
		Assert.equal(Rt.empty.anyMatch(Rt.pred), false);
		Assert.equal(Rt.stream().anyMatch(null), true);
		Assert.equal(Rt.stream().anyMatch(Rt.no), false);
		Assert.equal(Rt.stream().anyMatch(Rt.yes), true);
		Assert.equal(Rt.stream().anyMatch(Rt.pred), true);
		Assert.equal(Ex.empty.anyMatch(null), false);
		Assert.equal(Ex.empty.anyMatch(Ex.no), false);
		Assert.equal(Ex.empty.anyMatch(Ex.yes), false);
		Assert.equal(Ex.empty.anyMatch(Ex.pred), false);
		Assert.equal(Ex.stream().anyMatch(null), true);
		Assert.equal(Ex.stream().anyMatch(Ex.no), false);
		Assert.equal(Ex.stream().anyMatch(Ex.yes), true);
		Assert.equal(Ex.stream().anyMatch(Ex.pred), true);
	}

	@Test
	public void shouldMatchAll() throws IOException {
		Assert.equal(Rt.empty.allMatch(null), true);
		Assert.equal(Rt.empty.allMatch(Rt.no), true);
		Assert.equal(Rt.empty.allMatch(Rt.yes), true);
		Assert.equal(Rt.empty.allMatch(Rt.pred), true);
		Assert.equal(Rt.stream().allMatch(null), true);
		Assert.equal(Rt.stream().allMatch(Rt.no), false);
		Assert.equal(Rt.stream().allMatch(Rt.yes), true);
		Assert.equal(Rt.stream().allMatch(Rt.pred), false);
		Assert.equal(Ex.empty.allMatch(null), true);
		Assert.equal(Ex.empty.allMatch(Ex.no), true);
		Assert.equal(Ex.empty.allMatch(Ex.yes), true);
		Assert.equal(Ex.empty.allMatch(Ex.pred), true);
		Assert.equal(Ex.stream().allMatch(null), true);
		Assert.equal(Ex.stream().allMatch(Ex.no), false);
		Assert.equal(Ex.stream().allMatch(Ex.yes), true);
		Assert.equal(Ex.stream().allMatch(Ex.pred), false);
	}

	@Test
	public void shouldMatchNone() throws IOException {
		Assert.equal(Rt.empty.noneMatch(null), true);
		Assert.equal(Rt.empty.noneMatch(Rt.no), true);
		Assert.equal(Rt.empty.noneMatch(Rt.yes), true);
		Assert.equal(Rt.empty.noneMatch(Rt.pred), true);
		Assert.equal(Rt.stream().noneMatch(null), false);
		Assert.equal(Rt.stream().noneMatch(Rt.no), true);
		Assert.equal(Rt.stream().noneMatch(Rt.yes), false);
		Assert.equal(Rt.stream().noneMatch(Rt.pred), false);
		Assert.equal(Ex.empty.noneMatch(null), true);
		Assert.equal(Ex.empty.noneMatch(Ex.no), true);
		Assert.equal(Ex.empty.noneMatch(Ex.yes), true);
		Assert.equal(Ex.empty.noneMatch(Ex.pred), true);
		Assert.equal(Ex.stream().noneMatch(null), false);
		Assert.equal(Ex.stream().noneMatch(Ex.no), true);
		Assert.equal(Ex.stream().noneMatch(Ex.yes), false);
		Assert.equal(Ex.stream().noneMatch(Ex.pred), false);
	}

	@Test
	public void shouldBoxElements() throws IOException {
		Assert.stream(Rt.empty.boxed());
		Assert.stream(Rt.stream().boxed(), -1.0, 0.0, 1.0);
		Assert.stream(Ex.empty.boxed());
		Assert.stream(Ex.stream().boxed(), -1.0, 0.0, 1.0);
	}

	@Test
	public void shouldMapElements() throws IOException {
		Assert.stream(Rt.empty.map(null));
		Assert.stream(Rt.empty.map(Rt.op));
		Assert.stream(Rt.empty.mapEx(Ex.op));
		Assert.stream(Rt.stream().map(null));
		Assert.stream(Rt.stream().map(Rt.op), 1.0, -0.0, -1.0);
		Assert.stream(Rt.stream().mapEx(Ex.op), 1.0, -0.0, -1.0);
		Assert.stream(Ex.empty.map(null));
		Assert.stream(Ex.empty.map(Ex.op));
		Assert.stream(Ex.empty.mapRt(Rt.op));
		Assert.stream(Ex.stream().map(null));
		Assert.stream(Ex.stream().map(Ex.op), 1.0, -0.0, -1.0);
		Assert.stream(Ex.stream().mapRt(Rt.op), 1.0, -0.0, -1.0);
	}

	@Test
	public void shouldMapElementsToInt() throws IOException {
		Assert.stream(Rt.empty.mapToInt(null));
		Assert.stream(Rt.empty.mapToInt(Rt.intFn));
		Assert.stream(Rt.empty.mapToIntEx(Ex.intFn));
		Assert.stream(Rt.stream().mapToInt(null));
		Assert.stream(Rt.stream().mapToInt(Rt.intFn), 1, 0, -1);
		Assert.stream(Rt.stream().mapToIntEx(Ex.intFn), 1, 0, -1);
		Assert.stream(Ex.empty.mapToInt(null));
		Assert.stream(Ex.empty.mapToInt(Ex.intFn));
		Assert.stream(Ex.empty.mapToIntRt(Rt.intFn));
		Assert.stream(Ex.stream().mapToInt(null));
		Assert.stream(Ex.stream().mapToInt(Ex.intFn), 1, 0, -1);
		Assert.stream(Ex.stream().mapToIntRt(Rt.intFn), 1, 0, -1);
	}

	@Test
	public void shouldMapElementsToLong() throws IOException {
		Assert.stream(Rt.empty.mapToLong(null));
		Assert.stream(Rt.empty.mapToLong(Rt.longFn));
		Assert.stream(Rt.empty.mapToLongEx(Ex.longFn));
		Assert.stream(Rt.stream().mapToLong(null));
		Assert.stream(Rt.stream().mapToLong(Rt.longFn), 1L, 0L, -1L);
		Assert.stream(Rt.stream().mapToLongEx(Ex.longFn), 1L, 0L, -1L);
		Assert.stream(Ex.empty.mapToLong(null));
		Assert.stream(Ex.empty.mapToLong(Ex.longFn));
		Assert.stream(Ex.empty.mapToLongRt(Rt.longFn));
		Assert.stream(Ex.stream().mapToLong(null));
		Assert.stream(Ex.stream().mapToLong(Ex.longFn), 1L, 0L, -1L);
		Assert.stream(Ex.stream().mapToLongRt(Rt.longFn), 1L, 0L, -1L);
	}

	@Test
	public void shouldMapElementsToObj() throws IOException {
		Assert.stream(Rt.empty.mapToObj(null));
		Assert.stream(Rt.empty.mapToObj(Rt.objFn));
		Assert.stream(Rt.empty.mapToObjEx(Ex.objFn));
		Assert.stream(Rt.stream().mapToObj(null));
		Assert.stream(Rt.stream().mapToObj(Rt.objFn), "-1.0", "0.0", "1.0");
		Assert.stream(Rt.stream().mapToObjEx(Ex.objFn), "-1.0", "0.0", "1.0");
		Assert.stream(Ex.empty.mapToObj(null));
		Assert.stream(Ex.empty.mapToObj(Ex.objFn));
		Assert.stream(Ex.empty.mapToObjRt(Rt.objFn));
		Assert.stream(Ex.stream().mapToObj(null));
		Assert.stream(Ex.stream().mapToObj(Ex.objFn), "-1.0", "0.0", "1.0");
		Assert.stream(Ex.stream().mapToObjRt(Rt.objFn), "-1.0", "0.0", "1.0");
	}

	@Test
	public void shouldFlatMapElements() throws IOException {
		Assert.stream(Rt.empty.flatMap(null));
		Assert.stream(Rt.empty.flatMap(Rt.flatFn));
		Assert.stream(Rt.empty.flatMapEx(Ex.flatFn));
		Assert.stream(Rt.stream().flatMap(null));
		Assert.stream(Rt.stream().flatMap(Rt.flatFn), 1.0, 0.0, -1.0, -0.0, 0.0, 0.0, -1.0, 0.0,
			1.0);
		Assert.stream(Rt.stream().flatMapEx(Ex.flatFn), 1.0, 0.0, -1.0, -0.0, 0.0, 0.0, -1.0, 0.0,
			1.0);
		Assert.stream(Ex.empty.flatMap(null));
		Assert.stream(Ex.empty.flatMap(Ex.flatFn));
		Assert.stream(Ex.empty.flatMapRt(Rt.flatFn));
		Assert.stream(Ex.stream().flatMap(null));
		Assert.stream(Ex.stream().flatMap(Ex.flatFn), 1.0, 0.0, -1.0, -0.0, 0.0, 0.0, -1.0, 0.0,
			1.0);
		Assert.stream(Ex.stream().flatMapRt(Rt.flatFn), 1.0, 0.0, -1.0, -0.0, 0.0, 0.0, -1.0, 0.0,
			1.0);
	}

	@Test
	public void shouldLimitElements() throws IOException {
		Assert.stream(Rt.empty.limit(3));
		Assert.stream(Rt.stream().limit(0));
		Assert.stream(Rt.stream().limit(2), -1, 0);
		Assert.stream(Rt.stream().limit(5), -1, 0, 1);
		Assert.stream(Ex.empty.limit(3));
		Assert.stream(Ex.stream().limit(0));
		Assert.stream(Ex.stream().limit(2), -1, 0);
		Assert.stream(Ex.stream().limit(5), -1, 0, 1);
	}

	@Test
	public void shouldProvideDistinctElements() throws IOException {
		Assert.stream(Rt.empty.distinct());
		Assert.stream(Rt.of(1, 0, 0, -1, 1, -1).distinct(), 1, 0, -1);
		Assert.stream(Ex.empty.distinct());
		Assert.stream(Ex.of(1, 0, 0, -1, 1, -1).distinct(), 1, 0, -1);
	}

	@Test
	public void shouldProvideSortedElements() throws IOException {
		Assert.stream(Rt.empty.sorted());
		Assert.stream(Rt.of(0, -1, 1).sorted(), -1, 0, 1);
		Assert.stream(Ex.empty.sorted());
		Assert.stream(Ex.of(0, -1, 1).sorted(), -1, 0, 1);
	}

	@Test
	public void shouldProvideNextElement() throws IOException {
		Assert.equal(Rt.empty.next(), null);
		Assert.equal(Rt.empty.next(3), 3.0);
		var rt = Rt.stream();
		Assert.equal(rt.next(3), -1.0);
		Assert.equal(rt.next(), 0.0);
		Assert.equal(rt.next(3), 1.0);
		Assert.equal(rt.next(), null);
		Assert.equal(rt.next(3), 3.0);
		Assert.equal(Ex.empty.next(), null);
		Assert.equal(Ex.empty.next(3), 3.0);
		var ex = Ex.stream();
		Assert.equal(ex.next(3), -1.0);
		Assert.equal(ex.next(), 0.0);
		Assert.equal(ex.next(3), 1.0);
		Assert.equal(ex.next(), null);
		Assert.equal(ex.next(3), 3.0);
	}

	@Test
	public void shouldSkipElements() throws IOException {
		Assert.stream(Rt.empty.skip(2));
		Assert.stream(Rt.stream().skip(2), 1);
		Assert.stream(Rt.stream().skip(5));
		Assert.stream(Ex.empty.skip(2));
		Assert.stream(Ex.stream().skip(2), 1);
		Assert.stream(Ex.stream().skip(5));
	}

	@Test
	public void shouldDetermineIfEmpty() throws IOException {
		Assert.equal(Rt.empty.isEmpty(), true);
		var rt = Rt.of(1);
		Assert.equal(rt.isEmpty(), false);
		Assert.equal(rt.isEmpty(), true);
		Assert.equal(rt.isEmpty(), true);
		Assert.equal(Ex.empty.isEmpty(), true);
		var ex = Ex.of(1);
		Assert.equal(ex.isEmpty(), false);
		Assert.equal(ex.isEmpty(), true);
		Assert.equal(ex.isEmpty(), true);
	}

	@Test
	public void shouldDetermineCount() throws IOException {
		Assert.equal(Rt.empty.count(), 0L);
		Assert.equal(Rt.stream().count(), 3L);
		Assert.equal(Rt.stream().intCount(), 3);
		Assert.equal(Ex.empty.count(), 0L);
		Assert.equal(Ex.stream().count(), 3L);
		Assert.equal(Ex.stream().intCount(), 3);
	}

	@Test
	public void shouldProvideIterator() {
		Assert.iterator(Rt.empty.iterator());
		Assert.iterator(Rt.stream().iterator(), -1.0, 0.0, 1.0);
		Assert.iterator(Ex.empty.iterator());
		Assert.iterator(Ex.stream().iterator(), -1.0, 0.0, 1.0);
	}

	@Test
	public void shouldConsumeEachElement() throws IOException {
		Captor.ofDouble().applyDouble(Rt.empty::forEach).verifyDouble();
		Captor.ofDouble().applyDouble(Rt.empty::forEachEx).verifyDouble();
		Captor.ofDouble().applyDouble(Rt.stream()::forEach).verifyDouble(-1, 0, 1);
		Captor.ofDouble().applyDouble(Rt.stream()::forEachEx).verifyDouble(-1, 0, 1);
		Captor.ofDouble().applyDouble(c -> Ex.empty.forEach(c::accept)).verifyDouble();
		Captor.ofDouble().applyDouble(Ex.empty::forEachRt).verifyDouble();
		Captor.ofDouble().applyDouble(c -> Ex.stream().forEach(c::accept)).verifyDouble(-1, 0, 1);
		Captor.ofDouble().applyDouble(Ex.stream()::forEachRt).verifyDouble(-1, 0, 1);
	}

	@Test
	public void shouldCollectWithCollector() throws IOException {
		Assert.equal(Rt.empty.collect(Joiner.OR), "");
		Assert.equal(Rt.stream().collect((DoubleStream.Collector<Double, ?>) null), null);
		Assert.equal(Rt.stream().collect(Joiner.OR), "-1.0|0.0|1.0");
		Assert.array(Rt.of(1, 0, -1).collect(Collect.Doubles.sortedArray), -1, 0, 1);
		Assert.equal(Ex.empty.collect(Joiner.OR), "");
		Assert.equal(Ex.stream().collect((DoubleStream.Collector<Double, ?>) null), null);
		Assert.equal(Ex.stream().collect(Joiner.OR), "-1.0|0.0|1.0");
		Assert.array(Ex.of(1, 0, -1).collect(Collect.Doubles.sortedArray), -1, 0, 1);
	}

	@Test
	public void shouldCollectWithAccumulator() throws IOException {
		Assert.equal(Rt.empty.collect(StringBuilder::new, StringBuilder::append, //
			StringBuilder::toString), "");
		Assert.equal(Rt.stream().collect(null, (_, _) -> {}, _ -> ""), null);
		Assert.equal(Rt.stream().collect(StringBuilder::new, (_, _) -> {}, null), null);
		Assert.equal(Rt.stream().collect(StringBuilder::new, null, _ -> ""), "");
		Assert.equal(Rt.stream().collect(() -> null, (_, _) -> {}, _ -> ""), "");
		Assert.equal(Rt.stream().collect(StringBuilder::new, StringBuilder::append, //
			b -> "[" + b + "]"), "[-1.00.01.0]");
		Rt.stream().collect(Captor::of, Captor::accept).verify(-1.0, 0.0, 1.0);
		Assert.equal(Ex.empty.collect(StringBuilder::new, StringBuilder::append, //
			StringBuilder::toString), "");
		Assert.equal(Ex.stream().collect(null, (_, _) -> {}, _ -> ""), null);
		Assert.equal(Ex.stream().collect(StringBuilder::new, (_, _) -> {}, null), null);
		Assert.equal(Ex.stream().collect(StringBuilder::new, null, _ -> ""), "");
		Assert.equal(Ex.stream().collect(() -> null, (_, _) -> {}, _ -> ""), "");
		Assert.equal(Ex.stream().collect(StringBuilder::new, StringBuilder::append, //
			b -> "[" + b + "]"), "[-1.00.01.0]");
		Ex.stream().collect(Captor::of, Captor::accept).verify(-1.0, 0.0, 1.0);
	}

	@Test
	public void shouldReduceElements() throws IOException {
		Assert.equal(Rt.empty.reduce((_, _) -> 1), null);
		Assert.equal(Rt.stream().reduce(null), null);
		Assert.equal(Rt.stream().reduce(null, 1), 1.0);
		Assert.equal(Rt.stream().reduce((i, _) -> i), -1.0);
		Assert.equal(Rt.stream().reduce((i, _) -> i, 3), -1.0);
		Assert.equal(Ex.empty.reduce((_, _) -> 1, 3), 3.0);
		Assert.equal(Ex.stream().reduce(null), null);
		Assert.equal(Ex.stream().reduce(null, 1), 1.0);
		Assert.equal(Ex.stream().reduce((i, _) -> i), -1.0);
		Assert.equal(Ex.stream().reduce((i, _) -> i, 3), -1.0);
	}

	@Test
	public void shouldDetermineMin() throws IOException {
		Assert.equal(Rt.empty.min(0), 0.0);
		Assert.equal(Rt.stream().min(0), -1.0);
		Assert.equal(Rt.of(1, 0, -1).min(0), -1.0);
		Assert.equal(Ex.empty.min(0), 0.0);
		Assert.equal(Ex.stream().min(0), -1.0);
		Assert.equal(Ex.of(1, 0, -1).min(0), -1.0);
	}

	@Test
	public void shouldDetermineMax() throws IOException {
		Assert.equal(Rt.empty.max(0), 0.0);
		Assert.equal(Rt.stream().max(0), 1.0);
		Assert.equal(Rt.of(1, 0, -1).max(0), 1.0);
		Assert.equal(Ex.empty.max(0), 0.0);
		Assert.equal(Ex.stream().max(0), 1.0);
		Assert.equal(Ex.of(1, 0, -1).max(0), 1.0);
	}

	@Test
	public void shouldDetermineSum() throws IOException {
		Assert.equal(Rt.empty.sum(), 0.0);
		Assert.equal(Rt.of(0, -1).sum(), -1.0);
		Assert.equal(Ex.empty.sum(), 0.0);
		Assert.equal(Ex.of(0, -1).sum(), -1.0);
	}

	@Test
	public void shouldDetermineAverage() throws IOException {
		Assert.equal(Rt.empty.average(), 0.0);
		Assert.equal(Rt.of(0, -1).average(), -0.5);
		Assert.equal(Ex.empty.average(), 0.0);
		Assert.equal(Ex.of(0, -1).average(), -0.5);
	}
}
