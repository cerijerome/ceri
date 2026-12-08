package ceri.common.process;

import org.junit.jupiter.api.Test;
import ceri.common.test.Assert;

public class ShellTest {

	@Test
	public void testLiteral() {
		Assert.string(Shell.literal(null), null);
		Assert.string(Shell.literal(""), "''");
		Assert.string(Shell.literal('a'), "'a'");
		Assert.string(Shell.literal('\''), "''\\'''");
		Assert.string(Shell.literal('\"'), "'\"'");
		Assert.string(Shell.literal("a'b"), "'a'\\''b'");
	}

	@Test
	public void testQuote() {
		Assert.string(Shell.quote(null), null);
		Assert.string(Shell.quote(""), "\"\"");
		Assert.string(Shell.quote('a'), "\"a\"");
		Assert.string(Shell.quote('\''), "\"'\"");
		Assert.string(Shell.quote('\"'), "\"\\\"\"");
		Assert.string(Shell.quote("a\"b"), "\"a\\\"b\"");
	}

	@Test
	public void testAutoQuote() {
		Assert.equal(Shell.autoQuote(null), null);
		Assert.equal(Shell.autoQuote(""), "\"\"");
		Assert.equal(Shell.autoQuote('a'), "a");
		Assert.equal(Shell.autoQuote('\''), "\"'\"");
		Assert.equal(Shell.autoQuote('\"'), "\"\\\"\"");
		Assert.equal(Shell.autoQuote("ab"), "ab");
		Assert.equal(Shell.autoQuote("a\tb"), "\"a\tb\"");
	}

	@Test
	public void testCommandLine() {
		Assert.string(Shell.commandLineOf((Object[]) null), "");
		Assert.string(Shell.commandLineOf(null, null), "");
	}

	@Test
	public void testProcessCommandLine() {
		var b = new ProcessBuilder("cmd1", "cmd 2", "cmd # 3");
		Assert.equal(Shell.commandLine((ProcessBuilder) null), "");
		Assert.equal(Shell.commandLine(b), "cmd1 \"cmd 2\" \"cmd # 3\"");
	}

	@Test
	public void testQuoteRequired() {
		Assert.equal(Shell.quoteRequired(null), false);
		Assert.equal(Shell.quoteRequired(""), true);
		Assert.equal(Shell.quoteRequired("a"), false);
		Assert.equal(Shell.quoteRequired("'"), true);
		Assert.equal(Shell.quoteRequired("\""), true);
		Assert.equal(Shell.quoteRequired("a\tb"), true);
	}

}
