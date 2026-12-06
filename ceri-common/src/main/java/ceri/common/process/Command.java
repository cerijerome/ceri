package ceri.common.process;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import ceri.common.array.Array;
import ceri.common.array.RawArray;
import ceri.common.collect.Immutable;
import ceri.common.collect.Lists;
import ceri.common.function.Functions;
import ceri.common.reflect.Reflect;
import ceri.common.text.Strings;
import ceri.common.util.Basics;

/**
 * Utility to construct and run an executable command line. Construction is Not thread-safe.
 */
public abstract class Command<C extends Command<C>> {
	private final List<String> values;
	private List<Group> groups = null;
	private Processor processor;

	/**
	 * A command that only allows execution.
	 */
	public static class Exec extends Command<Exec> {
		private Exec() {}
		
		protected Exec(Processor processor, List<String> values) {
			super(processor, values);
		}
	}
	
	/**
	 * A general command.
	 */
	public static class General extends Command<General> {
		private General() {}

		protected General(Processor processor, List<String> values) {
			super(processor, values);
		}
		
		@Override
		public General addGroup(String prefix) {
			return super.addGroup(prefix);
		}
		
		@Override
		public General grouped(String option) {
			return super.grouped(option);
		}
		
		@Override
		public General grouped(int index, String option) {
			return super.grouped(index, option);
		}
		
		@Override
		public General argument(Object argument) {
			return super.argument(argument);
		}

		@Override
		public General arguments(Object... arguments) {
			return super.arguments(arguments);
		}
		
		@Override
		public General argumentf(String format, Object... args) {
			return super.argumentf(format, args);
		}
		
		@Override
		public General parameter(String name, Object value) {
			return super.parameter(name, value);
		}
		
		@Override
		public General add(Command<?> command) {
			return super.add(command);
		}
	}

	/**
	 * Creates a command that only allows execution.
	 */
	public static Exec executable(Object... arguments) {
		return new Exec().arguments(arguments);
	}

	/**
	 * Creates a general command exposing most command functionality.
	 */
	public static General general(Object... arguments) {
		return new General().arguments(arguments);
	}

	/**
	 * Command execution result.
	 */
	public record Result<T>(String out, Functions.Function<String, T> parser) {
		public T parse() {
			if (out == null || parser == null) return null;
			return parser.apply(out);
		}

		@Override
		public String toString() {
			return out;
		}
	}

	/**
	 * Represents an option group.
	 */
	private static class Group {
		private final String prefix;
		private int position = -1;

		private Group(String prefix) {
			this.prefix = Basics.def(prefix, "-");
		}
	}

	protected Command() {
		this(null, null);
	}

	protected Command(Processor processor, List<String> values) {
		this.processor = Basics.def(processor, Processor.DEFAULT);
		if (values == null) values = Lists.of();
		this.values = values;
	}

	/**
	 * Replaces the processor to execute the command.
	 */
	public C processor(Processor processor) {
		if (processor != null) this.processor = processor;
		return typedThis();
	}

	/**
	 * Returns the current processor.
	 */
	public Processor processor() {
		return processor;
	}

	/**
	 * Returns a read-only view of the command line values.
	 */
	public List<String> values() {
		return Immutable.wrap(values);
	}

	/**
	 * Returns the output from executing the command.
	 */
	public String exec() throws IOException {
		return processor.exec(values);
	}

	/**
	 * Returns the output from executing the command, with optional output parser.
	 */
	public <T> Result<T> result(Functions.Function<String, T> parser) throws IOException {
		if (parser == null) parser = _ -> null;
		return new Result<>(exec(), parser);
	}

	@Override
	public String toString() {
		return Shell.commandLine(values);
	}

	// shared

	/**
	 * Adds an option group.
	 */
	protected C addGroup(String prefix) {
		if (groups == null) groups = Lists.of();
		groups.add(new Group(prefix));
		return typedThis();
	}

	/**
	 * Appends an option to a group. The option should not include the prefix.
	 */
	protected C grouped(String option) {
		return grouped(0, option);
	}

	/**
	 * Appends an option to a group. The option should not include the prefix.
	 */
	protected C grouped(int index, String option) {
		if (index < 0 || option == null) return typedThis();
		var group = initGroup(index);
		values.set(group.position, value(group.position) + option);
		return typedThis();
	}

	/**
	 * Adds an argument. Arrays and iterable types are expanded.
	 */
	protected C argument(Object argument) {
		addExpanded(values, argument);
		return typedThis();
	}

	/**
	 * Adds arguments. Arrays and iterable types are expanded.
	 */
	protected C arguments(Object... arguments) {
		return argument(arguments);
	}

	/**
	 * Adds a formatted argument.
	 */
	protected C argumentf(String format, Object... args) {
		return argument(format == null ? null : Strings.format(format, args));
	}

	/**
	 * Adds an argument pair if the value is non-null.
	 */
	protected C parameter(String name, Object value) {
		return value == null ? typedThis() : arguments(name, value);
	}

	/**
	 * Add the command values to this command.
	 */
	protected C add(Command<?> command) {
		if (command != null) values.addAll(command.values);
		return typedThis();
	}

	/**
	 * Inserts this command's values at the start of the given command.
	 */
	protected <D extends Command<D>> D pre(D command) {
		if (command == null) return null;
		return command.insert(values);
	}

	/**
	 * Inserts the given values at the start of the value list.
	 */
	protected C insert(Collection<String> values) {
		this.values.addAll(0, values);
		moveGroups(values.size());
		return typedThis();
	}

	/**
	 * Returns the value at the given index, or null.
	 */
	protected String value(int index) {
		return Lists.at(values, index);
	}

	/**
	 * Returns a copy of the value list.
	 */
	protected List<String> copyValues() {
		return new ArrayList<>(values);
	}

	/**
	 * Returns the output from executing the current command with addition arguments. The arguments
	 * are not added to the current command.
	 */
	protected String execWith(Object... arguments) throws IOException {
		if (Array.isEmpty(arguments)) return exec();
		var values = addExpanded(copyValues(), arguments);
		return processor.exec(values);
	}

	/**
	 * Returns the output from executing the current command with addition arguments and optional
	 * output parser. The arguments are not added to the current command.
	 */
	protected <T> Result<T> resultWith(Functions.Function<String, T> parser, Object... arguments)
		throws IOException {
		if (parser == null) parser = _ -> null;
		return new Result<>(execWith(arguments), parser);
	}

	/**
	 * Creates a general command from the command.
	 */
	protected General asGeneral(Object... arguments) {
		return new General(processor(), copyValues()).arguments(arguments);
	}
	
	/**
	 * Creates an executable command from the command.
	 */
	protected Exec asExecutable(Object... arguments) {
		return new Exec(processor(), copyValues()).arguments(arguments);
	}
	
	// support

	private Group initGroup(int index) {
		if (groups == null) groups = Lists.of();
		while (groups.size() <= index)
			addGroup(null);
		var group = groups.get(index);
		if (group.position < 0) {
			group.position = values.size();
			values.add(group.prefix);
		}
		return group;
	}

	private void moveGroups(int inc) {
		if (groups == null) return;
		for (var group : groups)
			if (group.position >= 0) group.position += inc;
	}
	
	private C typedThis() {
		return Reflect.unchecked(this);
	}

	private static List<String> addExpanded(List<String> values, Object argument) {
		switch (argument) {
			case null -> {} // ignore
			case Iterable<?> iterable -> iterable.forEach(t -> addExpanded(values, t));
			case Object array when RawArray.isArray(array) -> RawArray.forEach(argument,
				t -> addExpanded(values, t));
			default -> values.add(argument.toString());
		}
		return values;
	}
}
