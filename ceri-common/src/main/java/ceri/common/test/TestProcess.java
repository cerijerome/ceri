package ceri.common.test;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import ceri.common.except.ExceptionAdapter;
import ceri.common.process.Command;
import ceri.common.process.Processor;
import ceri.common.time.Timeout;

public class TestProcess extends Process {
	public final TestIo.In in = TestIo.in();
	public final TestIo.In err = TestIo.in();
	public final TestIo.Out out = TestIo.out();
	public final CallSync.Supplier<Integer> exitValue = CallSync.supplier(0);
	public final CallSync.Supplier<Boolean> alive = CallSync.supplier(false);
	public final CallSync.Function<Timeout, Boolean> waitFor = CallSync.function(null, true);

	public static TestProcessor processor(String... autoResponses) {
		return new TestProcessor(autoResponses);
	}

	public static class TestProcessor extends Processor {
		public final CallSync.Function<List<String>, String> exec;

		private TestProcessor(String... autoResponses) {
			super(Processor.builder());
			exec = CallSync.function(null, autoResponses);
		}

		public <C extends Command<C>> C apply(C command) {
			return command.processor(this);
		}

		public void reset() {
			exec.reset();
		}

		public void assertCommand(String... command) {
			exec.assertAuto(Arrays.asList(command));
		}

		@Override
		public String exec(List<String> command) throws IOException {
			return exec.apply(command, ExceptionAdapter.io);
		}
	}

	/**
	 * Creates an instance with specified stdout, stderr and exit value.
	 */
	@SuppressWarnings("resource")
	public static TestProcess of(String in, String err, int exitValue) {
		var process = TestProcess.of();
		if (in != null) process.in.to.writeAscii(in);
		if (err != null) process.err.to.writeAscii(err);
		process.exitValue.autoResponses(exitValue);
		return process;
	}

	/**
	 * Creates a default instance.
	 */
	public static TestProcess of() {
		return new TestProcess();
	}

	protected TestProcess() {}

	/**
	 * Configures the processor to use this instance for each process.
	 */
	public Processor.Builder apply(Processor.Builder b) {
		return b.constructor(_ -> () -> this);
	}

	/**
	 * Reset all states.
	 */
	public void resetState() {
		in.resetState();
		err.resetState();
		out.resetState();
		exitValue.reset();
		waitFor.reset();
	}

	@Override
	public InputStream getInputStream() {
		return in;
	}

	@Override
	public InputStream getErrorStream() {
		return err;
	}

	@Override
	public OutputStream getOutputStream() {
		return out;
	}

	@Override
	public boolean isAlive() {
		return alive.get();
	}

	@Override
	public int exitValue() {
		return exitValue.get();
	}

	@Override
	public int waitFor() throws InterruptedException {
		return exitValue.getWithInterrupt();
	}

	@Override
	public boolean waitFor(long timeout, TimeUnit unit) throws InterruptedException {
		return waitFor.applyWithInterrupt(Timeout.of(timeout, unit));
	}

	@Override
	public void destroy() {}

	@Override
	public void close() throws IOException {
		in.close();
		err.close();
		out.close();
	}
}
