package ceri.process.nix;

import java.io.IOException;
import ceri.common.process.Command;
import ceri.common.util.Basics;

public class Sudo extends Command<Sudo> {
	private static final String PATH = "sudo";
	private static final String NON_INTERACTIVE = "-n";
	private static final String VERSION = "-V";

	public static Sudo of() {
		return Sudo.of(null);
	}

	public static Sudo of(String path) {
		return new Sudo(Basics.def(path, PATH));
	}

	private Sudo(String path) {
		argument(path);
	}

	public String version() throws IOException {
		return argument(VERSION).exec();
	}

	public Sudo nonInteractive() {
		return argument(NON_INTERACTIVE);
	}

	public <C extends Command<C>> C apply(C command) {
		return pre(command);
	}

	@Override
	public Sudo arguments(Object... arguments) {
		return super.arguments(arguments);
	}
}
