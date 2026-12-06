package ceri.process.mac;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import ceri.common.collect.Immutable;
import ceri.common.collect.Maps;
import ceri.common.collect.Node;
import ceri.common.process.Command;
import ceri.common.process.Processor;
import ceri.common.text.Regex;
import ceri.common.text.Strings;
import ceri.common.util.Basics;

/**
 * Mac command scutil.
 */
public class ScUtil {
	private static final String PATH = "scutil";
	private static final String GET_COMMAND = "--get";
	private static final String SET_COMMAND = "--set";
	private static final String DNS_COMMAND = "--dns";
	private static final String PROXY_COMMAND = "--proxy";
	private static final String NC_COMMAND = "--nc";
	private static final String RENEW_COMMAND = "--renew";
	private final String path;

	public static void main(String[] args) throws IOException {
		var cmd = ScUtil.of().get(Preference.HostName);
		System.out.println(cmd);
		System.out.println(cmd.exec());
	}
	
	/**
	 * Preference for get/set commands.
	 */
	public enum Preference {
		ComputerName,
		LocalHostName,
		HostName
	}

	/**
	 * Sub-commands for monitoring and interacting with VPN connections.
	 */
	public static class Nc extends Command<Nc> {
		private static final String LIST_COMMAND = "list";
		private static final String STATUS_COMMAND = "status";
		private static final String SHOW_COMMAND = "show";
		private static final String STATISTICS_COMMAND = "statistics";
		private static final String START_COMMAND = "start";
		private static final String STOP_COMMAND = "stop";

		/**
		 * Service connection state.
		 */
		public enum State {
			unknown("Unknown"),
			connecting("Connecting"),
			connected("Connected"),
			disconnected("Disconnected"),
			noService("No service");

			public final String state;

			/**
			 * Decodes type from command output text.
			 */
			public static State from(String state) {
				if (state != null) for (var en : State.values())
					if (Strings.equals(false, en.state, state)) return en;
				return State.unknown;
			}

			private State(String state) {
				this.state = state;
			}

			@Override
			public String toString() {
				return "(" + state + ")";
			}
		}

		/**
		 * Service information from a status command.
		 */
		public record Status(State state, Node<Void> data) {
			/**
			 * Decodes the status information from command output.
			 */
			public static Status from(String output) {
				var split = Regex.Split.LINE.array(output, 2);
				var state = State.from(split[0]);
				if (split.length == 1) return new Status(state, Node.of());
				return new Status(state, Parser.parse(split[1]));
			}

			@Override
			public String toString() {
				return state + ": " + data;
			}
		}

		/**
		 * Wrapper for the results of {@code scutil --nc statistics <service-name>}:
		 *
		 * <pre>
		 * 	{@code <dictionary>} {
		 * 		PPP : {@code <dictionary>} {
		 * 			BytesIn : 20337
		 * 			BytesOut : 16517
		 * 			ErrorsIn : 0
		 * 			ErrorsOut : 0
		 * 			PacketsIn : 77
		 * 			PacketsOut : 118
		 * 		}
		 * 	}
		 * </pre>
		 */
		public record Stats(Map<String, Integer> values) {
			public static final Stats NULL = new Stats(Immutable.map());

			/**
			 * Statistic value types.
			 */
			public enum Key {
				bytesIn("BytesIn"),
				bytesOut("BytesOut"),
				errorsIn("ErrorsIn"),
				errorsOut("ErrorsOut"),
				packetsIn("PacketsIn"),
				packetsOut("PacketsOut");

				public final String value;

				private Key(String value) {
					this.value = value;
				}
			}

			/**
			 * Decodes statistics from command output.
			 */
			public static Stats from(String output) {
				var values = Maps.<String, Integer>of();
				var node = Parser.parse(output).child(0, 0);
				node.namedChildren()
					.forEach((name, n) -> n.parse().asInt().accept(i -> values.put(name, i)));
				return new Stats(Immutable.wrap(values));
			}

			/**
			 * Provides the statistic of given type, or 0.
			 */
			public int value(Key key) {
				return value(key == null ? "" : key.value, 0);
			}

			/**
			 * Provides the statistic of given name, or default.
			 */
			public int value(String name, int def) {
				return values.getOrDefault(name, def);
			}

			/**
			 * Provides input packet error rate, or 0 if unavailable.
			 */
			public double packetErrorRateIn() {
				int packetsIn = value(Key.packetsIn);
				return packetsIn == 0 ? 0.0 : (double) value(Key.errorsIn) / packetsIn;
			}

			/**
			 * Provides output packet error rate, or 0 if unavailable.
			 */
			public double packetErrorRateOut() {
				int packetsOut = value(Key.packetsOut);
				return packetsOut == 0 ? 0.0 : (double) value(Key.errorsOut) / packetsOut;
			}
		}

		/**
		 * One line from scutil --nc list.
		 *
		 * <pre>
		 * * (state) id protocol --> device "name" [protocol:type]
		 * </pre>
		 */
		public record Item(boolean enabled, State state, String passwordHash, String protocol,
			String device, String name, String type) {

			public static final Item NULL = new Item(false, State.noService, "", "", "", "", "");
			private static final Pattern DECODE_REGEX = Pattern.compile(
				"(.) \\((.*)\\)\\s+(\\S+) (\\w+) --> (.*)\\s+\"(.*)\"\\s+\\[\\w+:(\\w+)\\]");
			private static final String ENABLED = "*";

			/**
			 * Decodes items from a lines of output.
			 */
			public static List<Item> fromList(String output) {
				return Regex.Split.LINE.stream(output).map(Item::from).nonNull().toList();
			}

			/**
			 * Decodes an item from a line of output.
			 */
			public static Item from(String line) {
				var m = Regex.find(DECODE_REGEX, line);
				if (!Regex.hasMatch(m)) return null;
				int i = 1;
				return new Item(ENABLED.equals(m.group(i++)), State.from(m.group(i++)),
					m.group(i++), m.group(i++), m.group(i++), m.group(i++), m.group(i++));
			}

			@Override
			public State state() {
				return Basics.def(state, State.unknown);
			}

			@Override
			public String toString() {
				if (state() == State.noService) return state().toString();
				return String.format("%s %-16s %s %s --> %-10s %-32s [%s:%s]",
					enabled() ? ENABLED : " ", state(), passwordHash(), protocol(), device(),
					"\"" + name() + "\"", protocol(), type());
			}
		}

		/**
		 * Service configuration from a show command.
		 */
		public record Show(Item item, Node<Void> data) {
			public static Show from(String output) {
				var split = Regex.Split.LINE.array(output, 2);
				var item = Item.from(split[0]);
				if (split.length == 1) return new Show(item, Node.of());
				return new Show(item, Parser.parse(split[1]));
			}

			@Override
			public String toString() {
				return item + Strings.EOL + data;
			}
		}

		/**
		 * A command to start a service.
		 */
		public static class Start extends Command<Start> {
			private static final String USER_PARAM = "--user";
			private static final String PASSWORD_PARAM = "--password";
			private static final String SECRET_PARAM = "--secret";

			private Start(Processor processor, List<String> values, String service) {
				super(processor, values);
				arguments(START_COMMAND, Strings.safe(service));
			}

			/**
			 * Sets the optional user argument.
			 */
			public Start user(String user) {
				return parameter(USER_PARAM, user);
			}

			/**
			 * Sets the optional password argument.
			 */
			public Start password(String password) {
				return parameter(PASSWORD_PARAM, password);
			}

			/**
			 * Sets the optional secret argument.
			 */
			public Start secret(String secret) {
				return parameter(SECRET_PARAM, secret);
			}
		}

		private Nc(String path) {
			arguments(path, NC_COMMAND);
		}

		/**
		 * Lists available network connection services. 
		 */
		public Command.Result<List<Item>> list() throws IOException {
			return resultWith(Item::fromList, LIST_COMMAND);
		}

		/**
		 * Provides service connection state and status information.
		 */
		public Command.Result<Status> status(String service) throws IOException {
			return resultWith(Status::from, STATUS_COMMAND, Strings.safe(service));
		}

		/**
		 * Provides configuration information for the service.
		 */
		public Command.Result<Show> show(String service) throws IOException {
			return resultWith(Show::from, SHOW_COMMAND, Strings.safe(service));
		}

		/**
		 * Provides statistics on bytes, packets and errors for the service.
		 */
		public Command.Result<Stats> statistics(String service) throws IOException {
			return resultWith(Stats::from, STATISTICS_COMMAND, Strings.safe(service));
		}

		/**
		 * Returns a command that starts the service.
		 */
		public Start start(String service) {
			return new Start(processor(), copyValues(), service);
		}

		/**
		 * Stops the service.
		 */
		public String stop(String service) throws IOException {
			return execWith(STOP_COMMAND, Strings.safe(service));
		}
	}

	/**
	 * Returns an instance with the default command path.
	 */
	public static ScUtil of() {
		return of(null);
	}

	/**
	 * Returns an instance with the specified command path.
	 */
	public static ScUtil of(String path) {
		return new ScUtil(path);
	}

	private ScUtil(String path) {
		this.path = Basics.def(path, PATH);
	}

	/**
	 * Returns a command that retrieves the specified preference.
	 */
	public Command.Exec get(Preference preference) {
		return Command.executable(path, GET_COMMAND,
			Basics.def(preference, Preference.ComputerName));
	}

	/**
	 * Returns a command that updates the specified preference. Requires super-user access.
	 */
	public Command.Exec set(Preference preference, String value) {
		return Command.executable(path, SET_COMMAND,
			Basics.def(preference, Preference.ComputerName), value);
	}

	/**
	 * Returns a command that reports the current DNS configuration.
	 */
	public Command.Exec dns() {
		return Command.executable(path, DNS_COMMAND);
	}

	/**
	 * Returns a command that reports the current proxy configuration.
	 */
	public Command.Exec proxy() {
		return Command.executable(path, PROXY_COMMAND);
	}

	/**
	 * Returns a command for interacting with VPN connections.
	 */
	public Nc nc() {
		return new Nc(path);
	}

	/**
	 * Returns a command that reevaluates the interface network configuration.
	 */
	public Command.Exec renew(String interfaceName) {
		return Command.executable(path, RENEW_COMMAND, Strings.safe(interfaceName));
	}
}
