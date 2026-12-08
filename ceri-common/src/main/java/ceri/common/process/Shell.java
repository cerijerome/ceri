package ceri.common.process;

import ceri.common.collect.Lists;
import ceri.common.function.Filters;
import ceri.common.stream.Stream;
import ceri.common.text.Chars;
import ceri.common.text.Joiner;
import ceri.common.text.Strings;

/**
 * Shell support.
 */
public class Shell {

	private Shell() {}

	public static String literal(Object value) {
		return literalChars(Strings.asCharSequence(value));
	}

	public static String quote(Object value) {
		return quoteChars(Strings.asCharSequence(value));
	}

	public static String autoQuote(Object value) {
		var s = Strings.asCharSequence(value);
		if (s == null) return null;
		return quoteRequired(s) ? quoteChars(s) : s.toString();
	}

	public static String commandLineOf(Object... args) {
		return commandLine(args);
	}

	public static String commandLine(Object[] args) {
		return commandLine(Lists.wrap(args));
	}

	public static String commandLine(Iterable<?> args) {
		return Stream.from(args).filter(Filters.NON_NULL).map(Shell::autoQuote)
			.collect(Joiner.SPACE);
	}

	public static String commandLine(ProcessBuilder builder) {
		return builder == null ? "" : commandLine(builder.command());
	}

	public static boolean quoteRequired(CharSequence arg) {
		if (arg == null) return false;
		if (arg.isEmpty()) return true;
		for (int i = 0; i < arg.length(); i++) {
			var c = arg.charAt(i);
			if (c == Chars.QUOT || c == Chars.SQUOT || Character.isWhitespace(c)) return true;
		}
		return false;
	}

	// support

	private static String literalChars(CharSequence s) {
		return quoteChars(Chars.SQUOT, "'\\''", s);
	}

	private static String quoteChars(CharSequence s) {
		return quoteChars(Chars.QUOT, "\\\"", s);
	}

	private static String quoteChars(char quote, String escapedQuote, CharSequence s) {
		if (s == null) return null;
		var b = new StringBuilder().append(quote);
		for (int i = 0; i < s.length(); i++) {
			var c = s.charAt(i);
			if (c == quote) b.append(escapedQuote);
			else b.append(c);
		}
		return b.append(quote).toString();
	}
}
