package ceri.common.concurrent;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import ceri.common.function.Closeables;
import ceri.common.function.Excepts;
import ceri.common.function.Functions;

/**
 * A single-threaded execution of callable or runnable.
 */
public class SimpleExecutor<E extends Exception, T> implements Functions.Closeable {
	private static final int TIMEOUT_MS_DEF = 3000;
	private final ExecutorService exec;
	private final Future<T> future;
	private final Functions.Function<Throwable, ? extends E> exceptionConstructor;
	private final int closeTimeoutMs;

	/**
	 * Starts running in a new thread.
	 */
	public static SimpleExecutor<RuntimeException, ?> run(Excepts.Runnable<?> runnable) {
		return run(runnable, RuntimeException::new);
	}

	/**
	 * Starts running in a new thread, with typed exceptions.
	 */
	public static <E extends Exception> SimpleExecutor<E, ?> run(Excepts.Runnable<?> runnable,
		Functions.Function<Throwable, ? extends E> exceptionConstructor) {
		return run(runnable, exceptionConstructor, TIMEOUT_MS_DEF);
	}

	/**
	 * Starts running in a new thread, with typed exceptions and a timeout for closing the thread.
	 */
	public static <E extends Exception> SimpleExecutor<E, ?> run(Excepts.Runnable<?> runnable,
		Functions.Function<Throwable, ? extends E> exceptionConstructor, int closeTimeoutMs) {
		return run(runnable, null, exceptionConstructor, closeTimeoutMs);
	}

	/**
	 * Starts running in a new thread. The value is available on completion.
	 */
	public static <T> SimpleExecutor<RuntimeException, T> run(Excepts.Runnable<?> runnable,
		T value) {
		return run(runnable, value, RuntimeException::new);
	}

	/**
	 * Starts running in a new thread, with typed exceptions. The value is available on completion.
	 */
	public static <E extends Exception, T> SimpleExecutor<E, T> run(Excepts.Runnable<?> runnable,
		T value, Functions.Function<Throwable, ? extends E> exceptionConstructor) {
		return run(runnable, value, exceptionConstructor, TIMEOUT_MS_DEF);
	}

	/**
	 * Starts running in a new thread, with typed exceptions and a timeout for closing the thread.
	 * The value is available on completion.
	 */
	public static <E extends Exception, T> SimpleExecutor<E, T> run(Excepts.Runnable<?> runnable,
		T value, Functions.Function<Throwable, ? extends E> exceptionConstructor,
		int closeTimeoutMs) {
		return call(() -> {
			runnable.run();
			return value;
		}, exceptionConstructor, closeTimeoutMs);
	}

	/**
	 * Starts running in a new thread. The call result is available on completion.
	 */
	public static <T> SimpleExecutor<RuntimeException, T> call(Callable<T> callable) {
		return call(callable, RuntimeException::new);
	}

	/**
	 * Starts running in a new thread, with typed exceptions. The call result is available on
	 * completion.
	 */
	public static <E extends Exception, T> SimpleExecutor<E, T> call(Callable<T> callable,
		Functions.Function<Throwable, ? extends E> exceptionConstructor) {
		return call(callable, exceptionConstructor, TIMEOUT_MS_DEF);
	}

	/**
	 * Starts running in a new thread, with typed exceptions and a timeout for closing the thread.
	 * The call result is available on completion.
	 */
	@SuppressWarnings("resource") // shouldn't be required
	public static <E extends Exception, T> SimpleExecutor<E, T> call(Callable<T> callable,
		Functions.Function<Throwable, ? extends E> exceptionConstructor, int closeTimeoutMs) {
		var exec = Executors.newSingleThreadExecutor();
		try {
			var future = exec.submit(callable);
			return new SimpleExecutor<>(exec, future, exceptionConstructor, closeTimeoutMs);
		} catch (RuntimeException e) {
			Closeables.close(exec, closeTimeoutMs);
			throw e;
		}
	}

	private SimpleExecutor(ExecutorService exec, Future<T> future,
		Functions.Function<Throwable, ? extends E> exceptionConstructor, int closeTimeoutMs) {
		this.exec = exec;
		this.future = future;
		this.exceptionConstructor = exceptionConstructor;
		this.closeTimeoutMs = closeTimeoutMs;
	}

	/**
	 * Waits for the completion value.
	 */
	public T get() throws E {
		return Concurrent.get(future, exceptionConstructor);
	}

	/**
	 * Waits for the completion value or fails with a timeout.
	 */
	public T get(int timeoutMs) throws E {
		return Concurrent.get(future, exceptionConstructor, timeoutMs);
	}

	/**
	 * Returns true if the thread has completed.
	 */
	public boolean completed() {
		return future.isDone();
	}

	/**
	 * Cancels the thread.
	 */
	public boolean cancel() {
		return future.cancel(true);
	}

	@Override
	public void close() {
		Closeables.close(exec, closeTimeoutMs);
	}
}
