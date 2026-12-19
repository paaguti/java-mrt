// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.utils;

import java.io.PrintStream;
import java.util.Objects;

/**
 * Lightweight debug logging helper.
 */
public final class Debug {

	public static final boolean compileDebug = false;

	public static volatile boolean doDebug = false;

	public static volatile PrintStream debugStream = System.err;

	private Debug() {
	}

	public static void setDebug(boolean debug) {
		doDebug = debug;
	}

	public static void setDebugStream(PrintStream stream) {
		debugStream = Objects.requireNonNull(stream, "debugStream");
	}

	public static void debug(String fmt, Object... objects) {
		if (!doDebug) {
			return;
		}
		debugStream.printf(fmt, objects);
	}

	public static void printf(String fmt, Object... objects) {
		debug(fmt, objects);
	}

	public static void println(String s) {
		if (!doDebug) {
			return;
		}
		debugStream.println(s);
	}

	public static void print(String s) {
		if (!doDebug) {
			return;
		}
		debugStream.print(s);
	}

	public static void dump(byte[] record) {
		if (!doDebug) {
			return;
		}
		RecordAccess.dump(debugStream, record);
	}
}
