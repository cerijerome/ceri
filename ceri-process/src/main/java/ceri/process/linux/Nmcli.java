package ceri.process.linux;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import ceri.common.collect.Immutable;
import ceri.common.collect.Maps;
import ceri.common.process.Columns;
import ceri.common.process.Command;
import ceri.common.process.Processor;
import ceri.common.property.Parser;
import ceri.common.text.Joiner;
import ceri.common.text.Regex;
import ceri.common.text.Strings;
import ceri.common.util.Basics;
import ceri.common.util.Truth;

/**
 * Linux command nmcli.
 */
public class Nmcli extends Command<Nmcli> {
	private static final String PATH = "nmcli";
	private static final String TERSE_OPTION = "-t";
	private static final String PRETTY_OPTION = "-p";
	private static final String MODE_PARAM = "-m";
	private static final String MODE_TABULAR = "tabular";
	private static final String MODE_MULTILINE = "multiline";
	private static final String FIELDS_PARAM = "-f";
	private static final String FIELDS_ALL = "all";
	private static final String ESCAPE_OPTION = "-e";
	private static final String VERSION_COMMAND = "-v";
	private static final String WAIT_PARAM = "-w";
	// private static final String GENERAL_COMMANDS = "general";
	// private static final String NETWORKING_COMMANDS = "networking";
	private static final String CONNECTION_COMMANDS = "con";
	// private static final String DEVICE_COMMANDS = "device";

	/**
	 * Sub-commands for connection management.
	 */
	public static class Connection extends Command<Connection> {
		private static final String SHOW_COMMAND = "show";
		private static final String UP_COMMAND = "up";
		private static final String DOWN_COMMAND = "down";
		private static final String ID_PARAM = "id";

		/**
		 * A simple connection profile.
		 */
		public record Item(String name, String uuid, String type, String device) {
			public static final Item NULL = new Item(null, null, null, null);
			private static final String NAME_COLUMN = "NAME";
			private static final String UUID_COLUMN = "UUID";
			private static final String TYPE_COLUMN = "TYPE";
			private static final String DEVICE_COLUMN = "DEVICE";

			/**
			 * Decodes a list of items from command output.
			 */
			public static List<Item> from(String output) {
				var lines = Regex.Split.LINE.list(output);
				if (lines.size() <= 1) return List.of();
				var columns = Columns.fromFixedWidthHeader(lines.get(0));
				lines = lines.subList(1, lines.size());
				return Immutable.adaptList(line -> from(columns.parseAsMap(line)), lines);
			}

			private static Item from(Map<String, String> map) {
				String name = map.get(NAME_COLUMN);
				String uuid = map.get(UUID_COLUMN);
				String type = map.get(TYPE_COLUMN);
				String device = map.get(DEVICE_COLUMN);
				return new Item(name, uuid, type, device);
			}

			/**
			 * Returns true if no profile information.
			 */
			public boolean isNull() {
				return name == null && uuid == null && type == null && device == null;
			}
		}

		/**
		 * A detailed connection profile.
		 */
		public record IdResult(Map<String, String> values) {
			public static final IdResult NULL = new IdResult(Immutable.map());
			private static final Pattern NAME_VALUE_SPLIT = Pattern.compile("(.*?):\\s*(.*)");
			private static final String NONE = "--";

			/**
			 * Common profile properties.
			 */
			public enum Key {
				conId("connection.id"),
				conUuid("connection.uuid"),
				conType("connection.type"),
				conIfaceName("connection.interface-name"),
				genState("GENERAL.STATE"),
				genVpn("GENERAL.VPN");

				public final String value;

				private Key(String value) {
					this.value = value;
				}
			}

			/**
			 * Decodes a profile from command output.
			 */
			public static IdResult from(String output) {
				var map = Maps.<String, String>link();
				for (var line : Regex.Split.LINE.array(output)) {
					var m = Regex.match(NAME_VALUE_SPLIT, line);
					if (m.hasMatch()) map.put(m.group(1), m.group(2));
				}
				return new IdResult(Immutable.wrap(map));
			}

			/**
			 * Returns true if no profile information.
			 */
			public boolean isNull() {
				return Maps.isEmpty(values());
			}

			/**
			 * Returns the property value, or empty string.
			 */
			public String get(Key key) {
				return key == null ? "" : value(key.value);
			}

			/**
			 * Returns a parser for the property value.
			 */
			public Parser.String parse(Key key) {
				return Parser.string(get(key));
			}

			/**
			 * Returns a value for a general property, or empty string.
			 */
			public String value(String key) {
				var value = Maps.get(values(), key, "");
				return NONE.equals(value) ? "" : value;
			}
		}

		private Connection(Processor processor, List<String> values) {
			super(processor, values);
			argument(CONNECTION_COMMANDS);
		}

		/**
		 * {@code nmcli connection show}<br/>
		 * Lists connection profiles. Example output:
		 *
		 * <pre>
		 * NAME  UUID                                  TYPE      DEVICE
		 * eth1  01fa0bf4-b6bd-484f-a9a3-2b10ff701dcd  ethernet  eth1
		 * eth0  2e9f0cdd-ea2f-4b63-b146-3b9a897c9e45  ethernet  eth0
		 * eth2  186053d4-9369-4a4e-87b8-d1f9a419f985  ethernet  eth2
		 * </pre>
		 */
		public Command.Result<List<Item>> show() throws IOException {
			return resultWith(Connection.Item::from, SHOW_COMMAND);
		}

		/**
		 * {@code nmcli connection show id [id]}<br/>
		 * Returns the profile for a specific connection. Example output:
		 * 
		 * <pre>
		 * connection.id:                          eth2
		 * connection.uuid:                        186053d4-9369-4a4e-87b8-d1f9a419f985
		 * connection.stable-id:                   --
		 * connection.type:                        802-3-ethernet
		 * connection.interface-name:              eth2
		 * connection.autoconnect:                 yes
		 * </pre>
		 */
		public Command.Result<IdResult> show(Object id) throws IOException {
			return resultWith(Connection.IdResult::from, SHOW_COMMAND, ID_PARAM, Strings.safe(id));
		}

		/**
		 * Activates a connection.
		 */
		public String up(Object id) throws IOException {
			return execWith(UP_COMMAND, ID_PARAM, Strings.safe(id));
		}

		/**
		 * De-activates a connection.
		 */
		public String down(Object id) throws IOException {
			return execWith(DOWN_COMMAND, ID_PARAM, Strings.safe(id));
		}
	}

	/**
	 * Return an instance with default command path.
	 */
	public static Nmcli of() {
		return of(null);
	}

	/**
	 * Return an instance with specified command path.
	 */
	public static Nmcli of(String path) {
		return new Nmcli(Basics.def(path, PATH));
	}

	private Nmcli(String path) {
		argument(path);
	}

	/**
	 * Terse output designed for script processing.
	 */
	public Nmcli terse() {
		return argument(TERSE_OPTION);
	}

	/**
	 * Human-readable output.
	 */
	public Nmcli pretty() {
		return argument(PRETTY_OPTION);
	}

	/**
	 * Tabular output, with one entry per line and one column per property.
	 */
	public Nmcli tabular() {
		return arguments(MODE_PARAM, MODE_TABULAR);
	}

	/**
	 * Multi-line output, with one property per line.
	 */
	public Nmcli multiline() {
		return arguments(MODE_PARAM, MODE_MULTILINE);
	}

	/**
	 * Include specified fields in output. All fields are shown if no fields are specified.
	 */
	public Nmcli fields(String... fields) {
		var value = Joiner.COMMA_COMPACT.joinAll(fields);
		return arguments(FIELDS_PARAM, Strings.isEmpty(value) ? FIELDS_ALL : value);
	}

	/**
	 * Do not escape colon and backslash in terse tabular mode.
	 */
	public Nmcli noEscape() {
		return arguments(ESCAPE_OPTION, Truth.no);
	}

	/**
	 * Returns the command version.
	 */
	public String version() throws IOException {
		return execWith(VERSION_COMMAND);
	}

	/**
	 * Specify wait time in seconds.
	 */
	public Nmcli waitSeconds(int seconds) {
		return arguments(WAIT_PARAM, seconds);
	}

	/**
	 * Connection sub-commands.
	 */
	public Connection connection() {
		return new Connection(processor(), copyValues());
	}
}
