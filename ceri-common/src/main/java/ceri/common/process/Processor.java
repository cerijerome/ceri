package ceri.common.process;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.List;
import ceri.common.data.ByteArray;
import ceri.common.function.Excepts;
import ceri.common.function.Functions;
import ceri.common.io.Io;
import ceri.common.io.IoStream;
import ceri.common.text.Strings;
import ceri.common.time.TimeSupplier;
import ceri.common.time.Timer;

/**
 * Executes a command line, capturing output and checking for errors.
 */
public class Processor {
	private static final Excepts.IntPredicate<IOException> IGNORE = _ -> true;
	private static final Excepts.IntPredicate<IOException> IS_ZERO = r -> r == 0;
	private static final Excepts.Predicate<IOException, String> IS_BLANK = Strings::isBlank;
	public static final Process NULL_PROCESS = nullProcess();
	public static final Processor DEFAULT = builder().build();
	public static final Processor LONG_RUNNING = builder().noTimeout().captureStdOut(false).build();
	public static final Processor IGNORE_EXIT_VALUE = builder().verifyExitValue(IGNORE).build();
	private final Functions.Function<List<String>, //
		Excepts.Supplier<IOException, Process>> constructor;
	private final int pollMs;
	private final int timeoutMs;
	private final boolean captureStdOut;
	private final Excepts.IntPredicate<IOException> verifyExitValue;
	private final Excepts.Predicate<IOException, String> verifyErr;

	/**
	 * Configures a processor.
	 */
	public static class Builder {
		// Allows tests to set process without sacrificing code coverage
		Functions.Function<List<String>, Excepts.Supplier<IOException, Process>> constructor =
			args -> new ProcessBuilder(args)::start;
		int pollMs = 50;
		int timeoutMs = 5000;
		boolean captureStdOut = true;
		Excepts.IntPredicate<IOException> verifyExitValue = IS_ZERO;
		Excepts.Predicate<IOException, String> verifyErr = IS_BLANK;

		private Builder() {}

		/**
		 * Copies settings from the given processor.
		 */
		public Builder copy(Processor processor) {
			return constructor(processor.constructor).pollMs(processor.pollMs)
				.timeoutMs(processor.timeoutMs).captureStdOut(processor.captureStdOut)
				.verifyExitValue(processor.verifyExitValue).verifyErr(processor.verifyErr);
		}

		/**
		 * Specifies how a command starts a process. Allows tests to override outputs.
		 */
		public Builder constructor(
			Functions.Function<List<String>, Excepts.Supplier<IOException, Process>> constructor) {
			this.constructor = constructor;
			return this;
		}

		/**
		 * Specify poll timeout for reading/emptying output buffer.
		 */
		public Builder pollMs(int pollMs) {
			this.pollMs = pollMs;
			return this;
		}

		/**
		 * Specify process timeout.
		 */
		public Builder timeoutMs(int timeoutMs) {
			this.timeoutMs = timeoutMs;
			return this;
		}

		/**
		 * Specify no process timeout.
		 */
		public Builder noTimeout() {
			this.timeoutMs = (int) Timer.INFINITE.period;
			return this;
		}

		/**
		 * Captures and returns stdout.
		 */
		public Builder captureStdOut(boolean captureStdOut) {
			this.captureStdOut = captureStdOut;
			return this;
		}

		/**
		 * Checks exit code. By default fails if non-zero.
		 */
		public Builder verifyExitValue(Excepts.IntPredicate<IOException> verifyExitValue) {
			this.verifyExitValue = verifyExitValue;
			return this;
		}

		/**
		 * Checks stderr output. By default fails if non-empty.
		 */
		public Builder verifyErr(Excepts.Predicate<IOException, String> verifyErr) {
			this.verifyErr = verifyErr;
			return this;
		}

		/**
		 * Creates the processor.
		 */
		public Processor build() {
			return new Processor(this);
		}
	}

	/**
	 * Reads available bytes from process input stream as a string.
	 */
	@SuppressWarnings("resource")
	public static String stdOut(Process process) throws IOException {
		return Io.availableString(process.getInputStream());
	}

	/**
	 * Reads available bytes from process error stream as a string.
	 */
	@SuppressWarnings("resource")
	public static String stdErr(Process process) throws IOException {
		return Io.availableString(process.getErrorStream());
	}

	/**
	 * Creates a new builder.
	 */
	public static Builder builder() {
		return new Builder();
	}

	protected Processor(Builder builder) {
		constructor = builder.constructor;
		pollMs = builder.pollMs;
		timeoutMs = builder.timeoutMs;
		captureStdOut = builder.captureStdOut;
		verifyExitValue = builder.verifyExitValue;
		verifyErr = builder.verifyErr;
	}

	/**
	 * Start building a new processor based on this instance.
	 */
	public Builder edit() {
		return builder().copy(this);
	}

	/**
	 * Executes the command line and returns stdout text.
	 */
	public String exec(String... command) throws IOException {
		return exec(Arrays.asList(command));
	}

	/**
	 * Executes the command line and returns stdout text.
	 */
	public String exec(List<String> command) throws IOException {
		if (command.isEmpty()) return null;
		try (var process = constructor.apply(command).get()) {
			return exec(process, command);
		}
	}

	// support

	private String exec(Process process, List<String> command) throws IOException {
		var stdOut = waitFor(process, command);
		verifyErr(process, command);
		verifyExitValue(process, command);
		return stdOut;
	}

	private String waitFor(Process process, List<String> command) throws IOException {
		if (captureStdOut) return waitForCapture(process, command);
		waitForProcess(process, command, Io::clear);
		return "";
	}

	private String waitForCapture(Process process, List<String> command) throws IOException {
		var buffer = ByteArray.Encoder.of();
		waitForProcess(process, command, buffer::transferAvailableFrom);
		return buffer.immutable().getString(0);
	}

	@SuppressWarnings("resource")
	private void waitForProcess(Process process, List<String> command,
		Excepts.Consumer<IOException, InputStream> consumer) throws IOException {
		var in = process.getInputStream();
		var timer = Timer.of(timeoutMs, TimeSupplier.millis).start();
		while (true) {
			consumer.accept(in);
			if (!process.isAlive()) return;
			if (timer.snapshot().expired())
				throw ioe(command, "Failed to complete in %d ms", timeoutMs);
			TimeSupplier.millis.delay(pollMs);
		}
	}

	private void verifyErr(Process process, List<String> command) throws IOException {
		var err = stdErr(process);
		if (verifyErr.test(err)) return;
		throw ioe(command, err.trim());
	}

	private void verifyExitValue(Process process, List<String> command) throws IOException {
		int exitValue = process.exitValue();
		if (verifyExitValue.test(exitValue)) return;
		throw ioe(command, "Exit value: " + exitValue);
	}

	private static IOException ioe(List<String> command, String format, Object... args) {
		return new IOException(
			"[" + Shell.commandLine(command) + "] " + Strings.format(format, args));
	}

	private static Process nullProcess() {
		return new Process() {
			@Override
			public void destroy() {}

			@Override
			public int exitValue() {
				return 0;
			}

			@Override
			public InputStream getErrorStream() {
				return IoStream.nullIn;
			}

			@Override
			public InputStream getInputStream() {
				return IoStream.nullIn;
			}

			@Override
			public OutputStream getOutputStream() {
				return IoStream.nullOut;
			}

			@Override
			public int waitFor() throws InterruptedException {
				return exitValue();
			}
		};
	}
}
