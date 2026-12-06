package ceri.common.process;

import org.junit.jupiter.api.Test;
import ceri.common.function.Functions;
import ceri.common.test.Assert;
import ceri.common.text.Parse;
import ceri.common.text.Regex;

public class CommandBehavior {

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
	public void shouldHandleNulls() {
		Assert.equal(new Command.Result<>(null, _ -> "test").parse(), null);
		Assert.equal(new Command.Result<>("test", null).parse(), null);
	}
}
