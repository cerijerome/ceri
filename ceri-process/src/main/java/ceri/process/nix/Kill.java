package ceri.process.nix;

import java.io.IOException;
import ceri.common.process.Command;
import ceri.common.util.Basics;

public class Kill extends Command<Kill> {
	private static final String PATH = "kill";

	public enum Signal {
		HUP(1), // hang up
		INT(2), // interrupt
		QUIT(3), // quit
		ABRT(6), // abort
		KILL(9), // non-catchable, non-ignorable kill
		ALRM(14), // alarm clock
		TERM(15); // software termination signal (default)

		public final int number;

		private Signal(int number) {
			this.number = number;
		}
	}

	public static Kill of() {
		return of(null);
	}

	public static Kill of(String path) {
		return new Kill(Basics.def(path, PATH));
	}

	private Kill(String path) {
		argument(path);
	}

	public Kill signal(Signal signal) {
		return signal == null ? this : argument("-" + signal.number);
	}

	public String exec(int... pids) throws IOException {
		return execWith(pids);
	}
}
