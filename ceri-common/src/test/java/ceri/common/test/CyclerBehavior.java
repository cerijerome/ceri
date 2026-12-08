package ceri.common.test;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import ceri.common.concurrent.Locker;

public class CyclerBehavior {
	private TestConcurrent.Lock lock;
	private CallSync.Function<Integer, Integer> sync;
	private Cycler.Cycle cycle;
	private Cycler cycler;

	@AfterEach
	public void afterEach() {
		cycler = Testing.close(cycler);
		cycle = null;
		sync = null;
		lock = null;
	}

	@Test
	public void testActiveCycle() {
		initCycle();
		cycler = Cycler.of(Locker.of());
		Assert.equal(Cycler.activeCycle(null), null);
		Assert.equal(Cycler.activeCycle(cycler), null);
		cycler.start(cycle);
		sync.await(-1);
		Assert.same(Cycler.activeCycle(cycler), cycle);
	}
	
	@Test
	public void shouldAllowNullCycle() {
		lock = TestConcurrent.lock();
		cycler = Cycler.of(Locker.of(lock), Integer.MAX_VALUE);
		lock.conditionAwait.awaitAuto();
		cycler.start(null);
		lock.conditionAwait.awaitAuto();
	}

	@Test
	public void shouldAllowCycleChanges() {
		cycler = Cycler.of(Locker.of(), Integer.MAX_VALUE);
		cycler.start(initCycle());
		sync.await(0);
		sync.await(10000);
		cycler.start(cycle);
		sync.await(0);
	}

	@Test
	public void shouldRunCycle() {
		cycler = Cycler.of(Locker.of());
		cycler.start(initCycle());
		sync.await(0);
		sync.await(0);
		sync.await(-1);
	}

	@Test
	public void shouldRunMaxLoops() {
		cycler = Cycler.of(Locker.of(), 3);
		cycler.start(initCycle());
		sync.await(0);
		sync.await(0);
		sync.await(0);
	}

	@Test
	public void shouldStopCycle() {
		cycler = Cycler.of(Locker.of(), 3);
		cycler.start(initCycle());
		cycler.stop();
	}

	private Cycler.Cycle initCycle() {
		sync = CallSync.function(0);
		cycle = sync::apply;
		return cycle;
	}
}
