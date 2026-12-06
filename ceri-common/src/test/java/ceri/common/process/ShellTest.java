package ceri.common.process;

import org.junit.jupiter.api.Test;
import ceri.common.test.Assert;

public class ShellTest {

	@Test
	public void testCommandLine() {
		var b = new ProcessBuilder("cmd1", "cmd 2", "cmd # 3");
		Assert.equal(Shell.commandLine(b), "cmd1 \"cmd 2\" \"cmd # 3\"");
	}
}
