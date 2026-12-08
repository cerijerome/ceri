package ceri.common.test;

import java.io.IOException;
import java.util.Date;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import ceri.common.concurrent.BoolCondition;
import ceri.common.concurrent.Locker;
import ceri.common.concurrent.SimpleExecutor;
import ceri.common.concurrent.ValueCondition;
import ceri.common.time.Timeout;

public class TestConcurrentBehavior {
	private TestConcurrent.Exec exec;
	private SimpleExecutor<RuntimeException, ?> simple;

	@AfterEach
	public void after() {
		exec = Testing.close(exec);
		simple = Testing.close(simple);
	}

	@Test
	public void testConstructorIsPrivate() {
		Assert.privateConstructor(TestConcurrent.class);
	}

	@Test
	public void shouldCaptureLockCalls() throws InterruptedException {
		var lock = TestConcurrent.lock();
		lock.lock();
		lock.lockInterruptibly();
		lock.tryLock();
		lock.tryLock(1, TimeUnit.MILLISECONDS);
		lock.locked.assertValues(Timeout.NULL, Timeout.NULL, Timeout.ZERO, Timeout.millis(1));
	}

	@Test
	public void shouldCaptureConditionCalls() {
		var lock = TestConcurrent.lock();
		var locker = Locker.of(lock);
		var condition = lock.newCondition();
		simple = TestConcurrent.threadRun(() -> {
			locker.run(() -> {
				condition.await();
				condition.awaitUninterruptibly();
				condition.awaitNanos(1000000000);
				condition.await(1, TimeUnit.SECONDS);
				condition.awaitUntil(new Date(System.currentTimeMillis() + 1000));
			});
		});
		while (!simple.completed())
			locker.run(condition::signal);
		lock.conditionAwait.assertCalls(5);
		var awaits = lock.conditionAwait.values().toArray(TestConcurrent.Lock.Await[]::new);
		int i = 0;
		Assert.equal(awaits[i++].timeout(), Timeout.NULL);
		Assert.equal(awaits[i++].timeout(), Timeout.NULL);
		Assert.equal(awaits[i++].timeout(), Timeout.nanos(1000000000));
		Assert.equal(awaits[i++].timeout(), Timeout.of(1, TimeUnit.SECONDS));
		Assert.yes(awaits[i++].timeout().timeout() <= 1000);
	}

	@Test
	public void shouldRunFuture() {
		var future = TestConcurrent.futureOf();
		future.run();
		Assert.yes(future.isDone());
	}

	@Test
	public void shouldGetFutureResult() throws InterruptedException, ExecutionException {
		var future = TestConcurrent.futureOf("test");
		Assert.equal(future.get(), "test");
		future.get.assertAuto(Timeout.NULL);
	}

	@Test
	public void shouldGetFutureTimeoutResult()
		throws InterruptedException, ExecutionException, TimeoutException {
		var future = TestConcurrent.futureOf("test");
		Assert.equal(future.get(1, TimeUnit.MILLISECONDS), "test");
		future.get.assertAuto(Timeout.millis(1));
	}

	@Test
	public void shouldGetFutureWithException() {
		var future = TestConcurrent.futureOf("test");
		future.get.error.setFrom(ErrorGen.IOX);
		Assert.thrownCause(ExecutionException.class, IOException.class, future::get);
	}

	@Test
	public void shouldGetFutureTimeoutWithException() {
		var future = TestConcurrent.futureOf("test");
		future.get.error.setFrom(ErrorGen.IOX);
		Assert.thrownCause(ExecutionException.class, IOException.class,
			() -> future.get(1, TimeUnit.MILLISECONDS));
	}

	@Test
	public void shouldAwaitExecTermination() throws InterruptedException {
		exec = TestConcurrent.exec();
		Assert.yes(exec.awaitTermination(1, TimeUnit.MILLISECONDS));
		exec.awaitTermination.assertAuto(Timeout.millis(1));
	}

	@Test
	public void shouldExecuteExec() throws InterruptedException, ExecutionException {
		exec = TestConcurrent.exec();
		Assert.equal(exec.submit(() -> "test").get(), "test");
		exec.execute.awaitAuto();
	}

	@Test
	public void shouldShutdownExec() {
		exec = TestConcurrent.exec();
		exec.shutdown();
		exec.shutdown.assertAuto(true);
		Assert.yes(exec.isShutdown());
		Assert.yes(exec.isTerminated());
	}

	@Test
	public void testRunRepeat() throws InterruptedException {
		var sync = BoolCondition.of();
		simple = TestConcurrent.runRepeat(sync::signal);
		sync.await();
		sync.await();
	}

	@Test
	public void testRunRepeatWithIndex() throws InterruptedException {
		var sync = ValueCondition.<Integer>of();
		simple = TestConcurrent.runRepeat(i -> sync.signal(i));
		sync.await(i -> i > 1);
	}

	@Test
	public void testThreadCall() {
		var sync = ValueCondition.<String>of();
		simple = TestConcurrent.threadCall(sync::await);
		sync.signal("test");
		Assert.equal(simple.get(), "test");
	}

	@Test
	public void testThreadRun() {
		var sync = BoolCondition.of();
		simple = TestConcurrent.threadRun(sync::await);
		sync.signal();
		simple.get();
	}
}
