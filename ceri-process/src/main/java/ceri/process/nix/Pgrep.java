package ceri.process.nix;

import java.io.IOException;
import ceri.common.process.Command;
import ceri.common.process.Processor;
import ceri.common.property.Parser;
import ceri.common.text.Regex;
import ceri.common.text.Strings;
import ceri.common.util.Basics;

public class Pgrep extends Command<Pgrep> {
	private static final Processor PROCESSOR =
		Processor.builder().verifyExitValue(r -> r == 0 || r == 1).build();
	private static final String PATH = "pgrep";
	private static final String FULL_OPTION = "-f";

	/**
	 * Runs pgrep to find matching pids, followed by kill.
	 */
	public static int[] kill(Kill.Signal signal, String pattern) throws IOException {
		int[] pids = Pgrep.of().full().result(pattern).parse();
		if (pids.length > 0) Kill.of().signal(signal).exec(pids);
		return pids;
	}

	public static Pgrep of() {
		return of(null);
	}

	public static Pgrep of(String path) {
		return new Pgrep(Basics.def(path, PATH));
	}

	private Pgrep(String path) {
		processor(PROCESSOR).argument(path);
	}

	public Pgrep full() {
		return argument(FULL_OPTION);
	}

	public Command.Result<int[]> result(String pattern) throws IOException {
		return resultWith(Pgrep::pids, pattern);
	}

	private static int[] pids(String output) {
		return Parser.string(output).split(Regex.SPACE).filter(Strings.Filter.NON_EMPTY)
			.toIntArray();
	}
}
