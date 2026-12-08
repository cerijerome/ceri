package ceri.common.process;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import ceri.common.test.Assert;
import ceri.common.test.ErrorGen;
import ceri.common.test.TestProcess;
import ceri.common.test.Testing;
import ceri.common.text.Strings;

public class ProcessorBehavior {
	private static final Processor PROCESSOR = Processor.builder().pollMs(0).timeoutMs(1)
		.captureStdOut(false).verifyErr(_ -> true).verifyExitValue(_ -> true).build();
	private TestProcess process;
	private Processor p;

	@AfterEach
	public void afterEach() {
		p = null;
		process = Testing.close(process);
	}

	@SuppressWarnings("resource")
	@Test
	public void testNullProcess() throws InterruptedException, IOException {
		var p = Processor.NULL_PROCESS;
		p.destroy();
		Assert.equal(p.exitValue(), 0);
		Assert.equal(p.waitFor(), 0);
		Assert.yes(p.waitFor(1, TimeUnit.MILLISECONDS));
		Assert.array(p.getInputStream().readAllBytes());
		Assert.array(p.getErrorStream().readAllBytes());
		p.getOutputStream().write(new byte[16]);
	}

	@Test
	public void testStdOut() throws IOException {
		process = TestProcess.of("test", null, 0);
		Assert.equal(Processor.stdOut(process), "test");
	}

	@Test
	public void testStdErr() throws IOException {
		process = TestProcess.of(null, "test", 0);
		Assert.equal(Processor.stdErr(process), "test");
	}

	@Test
	public void shouldBuildFromProcessor() {
		p = Processor.builder().timeoutMs(777).build();
		Assert.equal(Processor.builder().copy(p).timeoutMs, 777);
	}

	@Test
	public void shouldIgnoreEmptyCommand() throws IOException {
		Assert.isNull(Processor.DEFAULT.exec());
		Assert.thrown(() -> Processor.DEFAULT.exec(""));
	}

	@Test
	public void shouldCaptureStdOut() throws IOException {
		p = processor("stdout", "stderr", -1).captureStdOut(false).build();
		Assert.equal(p.exec("test"), "");
		p = processor("stdout", "stderr", -1).captureStdOut(true).build();
		Assert.equal(p.exec("test"), "stdout");
	}

	@Test
	public void shouldVerifyStdErr() throws IOException {
		p = processor("stdout", "", -1).build();
		Assert.equal(p.exec("test"), "");
		p = processor("stdout", "stderr", -1).verifyErr(Strings::isEmpty).build();
		Assert.io(() -> p.exec("test"));
	}

	@Test
	public void shouldVerifyExitCode() throws IOException {
		p = processor(Processor.DEFAULT, "stdout", "", 0).build();
		Assert.equal(p.exec("test"), "stdout");
		p = processor(Processor.DEFAULT, "stdout", "", 1).build();
		Assert.io(() -> p.exec("test"));
		p = processor(Processor.IGNORE_EXIT_VALUE, "stdout", "", 0).build();
		Assert.equal(p.exec("test"), "stdout");
		p = processor(Processor.IGNORE_EXIT_VALUE, "stdout", "", 1).build();
		Assert.equal(p.exec("test"), "stdout");
		p = processor(Processor.DEFAULT, "stdout", "", 0).verifyExitValue(r -> r < 0).build();
		Assert.io(() -> p.exec("test"));
	}

	@Test
	public void shouldVerifyTimeout() throws IOException {
		p = processor("stdout", "stderr", 0).build();
		Assert.equal(p.exec("test"), "");
		p = processor("stdout", "stderr", 0).build();
		process.alive.autoResponses(true);
		Assert.io(() -> p.exec("test"));
	}

	@Test
	public void shouldNotVerifyZeroTimeout() throws IOException {
		p = processor("stdout", "stderr", 0).timeoutMs(0).build();
		Assert.equal(p.exec("test"), "");
	}

	@Test
	public void shouldAllowNoTimeout() throws IOException {
		p = processor("stdout", "stderr", 0).noTimeout().build();
		Assert.equal(p.exec("test"), "");
	}

	@Test
	public void shouldStopOnInterruption() throws IOException {
		p = processor("stdout", "stderr", -1).noTimeout().build();
		process.alive.error.setFrom(ErrorGen.RIX);
		Assert.thrown(() -> p.exec("test"));
		process.out.assertAvailable(0);
	}

	@Test
	public void shouldCheckIfProcessIsAlive() throws IOException {
		p = processor("stdout", "", 0).timeoutMs(1000).build();
		process.alive.autoResponses(true, false);
		Assert.string(p.exec("test"), "");
	}

	private Processor.Builder processor(String in, String err, int exitValue) {
		return processor(PROCESSOR, in, err, exitValue);
	}

	private Processor.Builder processor(Processor processor, String in, String err, int exitValue) {
		process = Testing.close(process);
		process = TestProcess.of(in, err, exitValue);
		return process.apply(processor.edit());
	}
}
