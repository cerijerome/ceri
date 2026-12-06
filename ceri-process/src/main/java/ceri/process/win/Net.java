package ceri.process.win;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.FormatStyle;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import ceri.common.collect.Lists;
import ceri.common.function.Functions;
import ceri.common.process.Command;
import ceri.common.process.Processor;
import ceri.common.text.Regex;
import ceri.common.time.Dates;
import ceri.common.util.Basics;

/**
 * Windows command 'net'.
 */
public class Net extends Command<Net> {
	private static final Pattern COMPUTER_NAME_REGEX = Pattern.compile("for\\s+\\\\*(\\S+)");
	private static final Pattern SINCE_REGEX = Pattern.compile("since\\s+(.*)");
	private static final String YEAR_PATTERN = "[uuuu][uu]";
	private static final String TIME_PATTERN = " [h:mm[:ss][ ]a][H:mm[:ss]]";
	private static final DateTimeFormatter FORMATTER = formatter(Locale.getDefault());
	private static final String PATH = "net";

	/**
	 * Windows command 'net stats srv/workstation'. Example format:
	 * 
	 * <pre>
	 * [Server|Workstation] Statistics for \\Computer_Name
	 * Statistics since 1/10/2020 12:01:58 AM
	 * </pre>
	 */
	public static class Stats extends Command<Stats> {
		private static final String STATS = "stats";
		private static final String SERVER = "srv";
		private static final String WORKSTATION = "workstation";

		/**
		 * System information.
		 */
		public record Info(String computerName, ZonedDateTime since) {
			public static Info from(String output) {
				var lines = Regex.Split.LINE.list(output);
				int i = 0;
				var computerName = match(lines, i++, COMPUTER_NAME_REGEX, m -> m.group(1));
				var since = match(lines, i++, SINCE_REGEX,
					m -> LocalDateTime.parse(m.group(1), FORMATTER).atZone(ZoneId.systemDefault()));
				return new Info(computerName, since);
			}
		}

		private Stats(Processor processor, List<String> values) {
			super(processor, values);
			argument(STATS);
		}

		public Command.Result<Info> server() throws IOException {
			return resultWith(Info::from, SERVER);
		}

		public Command.Result<Info> workstation() throws IOException {
			return resultWith(Info::from, WORKSTATION);
		}
	}

	public static Net of() {
		return of(null);
	}

	public static Net of(String path) {
		return new Net(Basics.def(path, PATH));
	}

	private Net(String path) {
		argument(path);
	}

	public Stats stats() {
		return new Stats(processor(), copyValues());
	}

	// support

	private static DateTimeFormatter formatter(Locale locale) {
		// Modifies short local date format, and appends time format. Keeps local day/month order
		var datePattern = Dates.dateTimePattern(FormatStyle.SHORT, null, locale);
		datePattern = datePattern.replaceFirst("M+", "M");
		datePattern = datePattern.replaceFirst("d+", "d");
		datePattern = datePattern.replaceFirst("[yu]+", YEAR_PATTERN);
		return new DateTimeFormatterBuilder().parseCaseInsensitive()
			.appendPattern(datePattern + TIME_PATTERN).toFormatter(locale);
	}

	private static <T> T match(List<String> lines, int i, Pattern p,
		Functions.Function<Matcher, T> function) {
		return Regex.findApply(p, Lists.at(lines, i), function, null);
	}
}
