package ceri.process.mac;

import java.io.IOException;
import ceri.common.process.Command;
import ceri.common.util.Basics;

/**
 * MacOs command ioreg.
 */
public class Ioreg extends Command<Ioreg> {
	private static final String PATH = "ioreg";
	private static final String XML_OPTION = "a";
	private static final String FORMAT_OPTION = "f";
	private static final String INHERITANCE_OPTION = "i";
	private static final String ALL_PROPERTIES_OPTION = "l";
	private static final String ROOTED_OPTION = "r";
	private static final String HEX_OPTION = "x";
	private static final String CLASS_PARAM = "-c";
	private static final String DEPTH_PARAM = "-d";
	private static final String KEY_PARAM = "-k";
	private static final String NAME_PARAM = "-n";
	private static final String PLANE_PARAM = "-p";
	private static final String WIDTH_PARAM = "-w";

	public static void main(String[] args) throws IOException {
		var ioreg = Ioreg.of().xml().format().hex().depth(2);
		System.out.println(ioreg);
		System.out.println(ioreg.exec());
	}
	
	public static Ioreg of() {
		return of(null);
	}

	public static Ioreg of(String path) {
		return new Ioreg(Basics.def(path, PATH));
	}

	private Ioreg(String path) {
		argument(path);
	}

	public Ioreg xml() {
		return grouped(XML_OPTION);
	}
	
	public Ioreg format() {
		return grouped(FORMAT_OPTION);
	}
	
	public Ioreg inheritance() {
		return grouped(INHERITANCE_OPTION);
	}
	
	public Ioreg allProperties() {
		return grouped(ALL_PROPERTIES_OPTION);
	}
	
	public Ioreg rooted() {
		return grouped(ROOTED_OPTION);
	}
	
	public Ioreg hex() {
		return grouped(HEX_OPTION);
	}
	
	public Ioreg className(String className) {
		return parameter(CLASS_PARAM, className);
	}

	public Ioreg depth(int depth) {
		return arguments(DEPTH_PARAM, depth);
	}

	public Ioreg key(String fullKey) {
		return parameter(KEY_PARAM, fullKey);
	}

	public Ioreg name(String name) {
		return parameter(NAME_PARAM, name);
	}

	public Ioreg plane(String plane) {
		return parameter(PLANE_PARAM, plane);
	}

	public Ioreg width(int width) {
		return arguments(WIDTH_PARAM, width);
	}
}
