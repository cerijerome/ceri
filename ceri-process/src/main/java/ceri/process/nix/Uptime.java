package ceri.process.nix;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import ceri.common.process.Command;
import ceri.common.text.Parse;
import ceri.common.text.Regex;
import ceri.common.time.Dates;
import ceri.common.util.Basics;
import ceri.common.util.Os;
import ceri.process.win.Net;

/**
 * Linux/OSX command 'uptime'.
 */
public class Uptime extends Command<Uptime> {
	private static final String PATH = "uptime";
	private static final Pattern REGEX =
		Pattern.compile("up\\s+(?:(\\d+)\\s+days?,\\s+)?(?:(\\d+):(\\d++))?(?:(\\d+)\\s+min)?");

	/**
	 * Determine system uptime in milliseconds. Calls 'uptime' for Linux/OSX, and 'net stats srv'
	 * for Windows. If process call fails, JVM uptime is used.
	 */
	public static long systemMs() {
		try {
			var os = Os.info();
			if (os.linux || os.mac) return Uptime.of().result().parse();
			long startTime = Net.of().stats().server().parse().since().toInstant().toEpochMilli();
			return System.currentTimeMillis() - startTime;
		} catch (IOException | RuntimeException e) {
			// Uptime not available
		}
		return Dates.jvmUptimeMs(); // Use JVM uptime by default
	}
	
	public static Uptime of() {
		return of(null);
	}

	public static Uptime of(String path) {
		return new Uptime(Basics.def(path, PATH));
	}

	private Uptime(String path) {
		argument(path);
	}

	public Command.Result<Long> result() throws IOException {
		return result(Uptime::extractMs);
	}

	private static long extractMs(String output) {
		var m = Regex.validFind(REGEX, output, "output");
		int i = 1;
		int days = Parse.parseInt(m.group(i++), 0);
		int hours = Parse.parseInt(m.group(i++), 0);
		int minutes = Parse.parseInt(m.group(i++), 0);
		minutes += Parse.parseInt(m.group(i++), 0);
		return TimeUnit.DAYS.toMillis(days) + TimeUnit.HOURS.toMillis(hours)
			+ TimeUnit.MINUTES.toMillis(minutes);
	}
}
