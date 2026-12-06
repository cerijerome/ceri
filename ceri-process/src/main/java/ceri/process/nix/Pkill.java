package ceri.process.nix;

import java.io.IOException;
import ceri.common.process.Command;
import ceri.common.util.Basics;

public class Pkill extends Command<Pkill> {
	private static final String PATH = "pkill";
	private static final String FULL_OPTION = "-f";

	public static Pkill of() {
		return of(null);
	}

	public static Pkill of(String path) {
		return new Pkill(Basics.def(path, PATH));
	}

	private Pkill(String path) {
		argument(path);
	}

	public Pkill full() {
		return argument(FULL_OPTION);
	}

	public Pkill signal(Kill.Signal signal) {
		return signal == null ? this : argument("-" + signal.number);
	}

	public String exec(String pattern) throws IOException {
		return execWith(pattern);
	}
}
