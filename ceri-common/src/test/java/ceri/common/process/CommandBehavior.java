package ceri.common.process;

import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;
import ceri.common.collect.Lists;
import ceri.common.function.Functions;
import ceri.common.test.Assert;
import ceri.common.test.TestProcess;
import ceri.common.test.TestProcess.TestProcessor;
import ceri.common.text.Parse;
import ceri.common.text.Regex;
import ceri.common.text.Strings;

public class CommandBehavior {
	private TestProcessor proc;

	public static class Cmd extends Command<Cmd> {
		private Cmd() {
			argument("cmd");
		}

		@Override
		public Cmd arguments(Object... arguments) {
			return super.arguments(arguments);
		}

		@Override
		public <D extends Command<D>> D pre(D command) {
			return super.pre(command);
		}

		@Override
		public String execWith(Object... arguments) throws IOException {
			return super.execWith(arguments);
		}

		public Command.Result<Integer> resultWith(Object... arguments) throws IOException {
			return super.resultWith(Strings::length, arguments);
		}

		public Command.Exec ex() {
			return asExecutable("ex");
		}

		public Command.General gen() {
			return asGeneral("gen");
		}
	}

	@Test
	public void shouldProvideAnExecutableCommand() throws IOException {
		var command = out(new Cmd().ex(), "out");
		Assert.string(command.exec(), "out");
		assertValues(command, "cmd", "ex");
	}

	@Test
	public void shouldProvideAGeneralCommand() throws IOException {
		var command = out(new Cmd().gen(), "out");
		command.grouped("a").grouped("B");
		command.arguments(new int[] { -1, 1 });
		command.argumentf("%03d", 1);
		command.parameter("p", 0.1);
		command.add(Command.general("g", null, Double.NaN));
		Assert.string(command.exec(), "out");
		assertValues(command, "cmd", "gen", "-aB", "-1", "1", "001", "p", "0.1", "g", "NaN");
	}

	@Test
	public void shouldParseResult() {
		Functions.Function<String, int[]> parser =
			s -> Regex.Split.COMMA.stream(s).mapToInt(Parse::parseInt).toArray();
		var output = new Command.Result<>("1, 2, 3", parser);
		Assert.equal(output.out(), "1, 2, 3");
		Assert.equal(output.toString(), "1, 2, 3");
		Assert.array(output.parse(), 1, 2, 3);
	}

	@Test
	public void shouldHandleResultWithNulls() {
		Assert.equal(new Command.Result<>(null, _ -> "test").parse(), null);
		Assert.equal(new Command.Result<>("test", null).parse(), null);
	}

	@Test
	public void shouldSetProcessor() {
		var command = Command.executable("ex", 1).processor(Processor.LONG_RUNNING);
		Assert.same(command.processor(), Processor.LONG_RUNNING);
		Assert.same(command.processor(null).processor(), Processor.LONG_RUNNING);
	}

	@Test
	public void shouldProvideResultWithParser() throws IOException {
		var command = out(Command.executable("ex", null, 1), "out");
		assertResult(command.result(Strings::length), 3, "out");
	}

	@Test
	public void shouldProvideStringRepresentation() {
		Assert.string(Command.general("gen", "-a 1", 3, "'q'", "\"Q\""),
			"gen \"-a 1\" 3 \"'q'\" \"\\\"Q\\\"\"");
	}

	@Test
	public void shouldGroupOptions() {
		var command = Command.general("gen");
		command.addGroup("");
		command.grouped("a").grouped(2, "A").grouped(-1, "aa").grouped(null);
		command.grouped("B").grouped(2, "b");
		assertValues(command, "gen", "aB", "-Ab");
	}

	@Test
	public void shouldFormatArgument() {
		var command = Command.general("gen").argumentf("%03d", 1).argumentf(null, 1);
		assertValues(command, "gen", "001");
	}

	@Test
	public void shouldSetParameters() {
		var command =
			Command.general("gen").parameter("-a", 1).parameter(null, 2).parameter("-b", null);
		assertValues(command, "gen", "-a", "1");
	}

	@Test
	public void shouldAddCommands() {
		var command =
			Command.general("gen", 1).add(null).add(Command.general("gen2", "-a")).argument("B");
		assertValues(command, "gen", "1", "gen2", "-a", "B");
	}

	@Test
	public void shouldInsertCommand() {
		var pre = new Cmd().arguments(-1);
		Assert.equal(pre.pre(null), null);
		var command = pre.pre(Command.general("gen", 1));
		assertValues(command, "cmd", "-1", "gen", "1");
		command = pre.pre(Command.general("gen", 1).grouped("a").argument(2)).grouped("B");
		assertValues(command, "cmd", "-1", "gen", "1", "-aB", "2");
		command = pre.pre(Command.general("gen", 1).addGroup("+").argument(2)).grouped("B");
		assertValues(command, "cmd", "-1", "gen", "1", "2", "+B");
	}

	@Test
	public void shouldExpandArguments() {
		var command = Command.general("gen").arguments( //
			new int[][] { { 1, 0 }, null, { -1 } }, new double[] { 0.1, 1.0 }, //
			Lists.ofAll(3, null, new int[] { -3, 33 }), List.of("a", "B"));
		assertValues(command, "gen", //
			"1", "0", "-1", "0.1", "1.0", //
			"3", "-3", "33", "a", "B");
	}

	@Test
	public void shouldExecuteWithAdditionalArguments() throws IOException {
		var command = out(new Cmd(), "out");
		Assert.string(command.execWith(), "out");
		assertValues(command, "cmd");
		proc.exec.assertAuto(List.of("cmd"));
		command = out(new Cmd(), "out");
		Assert.string(command.execWith(1, -1), "out");
		assertValues(command, "cmd");
		proc.exec.assertAuto(List.of("cmd", "1", "-1"));
	}

	@Test
	public void shouldParseResultWithAdditionalArguments() throws IOException {
		var command = out(new Cmd(), "out");
		assertResult(command.resultWith(1, -1), 3, "out");
		assertValues(command, "cmd");
		proc.exec.assertAuto(List.of("cmd", "1", "-1"));
	}

	// support

	private <C extends Command<C>> C out(C command, String... outs) {
		proc = TestProcess.processor(outs);
		return command.processor(proc);
	}

	private static void assertValues(Command<?> command, String... values) {
		Assert.ordered(command.values(), values);
	}

	private static <T> void assertResult(Command.Result<T> result, T parsed, String format,
		Object... args) {
		if (format != null) Assert.string(result.out(), format, args);
		Assert.equal(result.parse(), parsed);
	}
}
