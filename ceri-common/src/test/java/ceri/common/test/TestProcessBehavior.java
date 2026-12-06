package ceri.common.test;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import ceri.common.array.Array;
import ceri.common.process.Command;
import ceri.common.time.Timeout;

public class TestProcessBehavior {
	private TestProcess p;

	@AfterEach
	public void afterEach() {
		p = Testing.close(p);
	}

	@Test
	public void shouldInitialize() {
		p = TestProcess.of(null, null, 0);
		Assert.equal(p.exitValue(), 0);
	}

	@SuppressWarnings("resource")
	@Test
	public void shouldReset() throws IOException {
		p = TestProcess.of("in", "err", 0);
		p.getOutputStream().write(Array.BYTE.of(1, 2, 3));
		Assert.equal(p.getInputStream().available(), 2);
		Assert.equal(p.getErrorStream().available(), 3);
		p.out.assertAvailable(3);
		p.resetState();
		Assert.equal(p.getInputStream().available(), 0);
		Assert.equal(p.getErrorStream().available(), 0);
		p.out.assertAvailable(0);
	}

	@Test
	public void shouldProvideProcessor() throws IOException {
		var p = TestProcess.processor("test");
		Assert.equal(p.exec("a", "b", "c"), "test");
		p.assertCommand("a", "b", "c");
	}

	@Test
	public void shouldApplyProcessorToCommand() throws IOException {
		var p = TestProcess.processor("test");
		var command = Command.executable("test", null, "-h");
		Assert.string(p.apply(command).exec(), "test");
		p.assertCommand("test", "-h");
	}

	@Test
	public void shouldResetProcessor() throws IOException {
		var p = TestProcess.processor("test");
		p.exec.error.setFrom(ErrorGen.RTX);
		p.reset();
		Assert.equal(p.exec(), "test");
	}

	@Test
	public void shouldWaitForProcess() throws InterruptedException {
		p = TestProcess.of("in", "err", 1);
		Assert.equal(p.waitFor(), 1);
		p.exitValue.error.setFrom(ErrorGen.INX);
		Assert.thrown(() -> p.waitFor());
	}

	@Test
	public void shouldWaitForProcessWithTimeout() throws InterruptedException {
		p = TestProcess.of("in", "err", 1);
		Assert.equal(p.waitFor(100, TimeUnit.MILLISECONDS), true);
		p.waitFor.assertValues(Timeout.millis(100));
	}
}
