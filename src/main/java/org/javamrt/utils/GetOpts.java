// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.utils;

import java.io.PrintStream;
import java.util.Arrays;
import java.util.Objects;

/**
 * Parse command line options in POSIX/GNU style.
 *
 * @author paag
 * @version 2.00
 */
public class GetOpts {
	/**
	 * Next argument index to process.
	 */
	public int optind = 0;
	/**
	 * Current option argument, if any.
	 */
	public String optarg = null;
	public String opterr = null;
	public String optopt = null;

	private final String[] args;
	private final LongOpt[] options;

	public GetOpts(String[] args, LongOpt... options) {
		this.args = Objects.requireNonNull(args, "args").clone();
		this.options = Objects.requireNonNull(options, "options").clone();
		this.optind = 0;
	}

	public GetOpts(String[] args, String optString) {
		this.args = Objects.requireNonNull(args, "args").clone();
		Objects.requireNonNull(optString, "optString");
		this.optind = 0;

		char[] optChars = optString.toCharArray();
		int optCount = 0;
		for (int pos = 0; pos < optChars.length; pos++) {
			if (optChars[pos] != ':') {
				optCount++;
			}
		}
		LongOpt[] parsed = new LongOpt[optCount];

		int idx = 0;
		for (int pos = 0; pos < optChars.length; pos++) {
			if (optChars[pos] == ':') {
				continue;
			}
			boolean hasArg = (pos + 1 < optChars.length) && (optChars[pos + 1] == ':');
			parsed[idx++] = new LongOpt(optChars[pos], null, hasArg);
			if (hasArg) {
				pos++;
			}
		}
		this.options = (idx != parsed.length) ? Arrays.copyOf(parsed, idx) : parsed;
	}

	private char nextShortOption(String currentArg) {
		char c = currentArg.charAt(1);
		for (LongOpt option : options) {
			if (option.shortOpt < '0') {
				continue;
			}
			if (c == option.shortOpt) {
				this.optopt = String.valueOf(option.shortOpt);
				this.optind++;
				if (option.hasArg) {
					if (this.optind >= args.length) {
						this.opterr = currentArg.substring(1);
						return (char) 255;
					}
					this.optarg = this.args[this.optind++];
				}
				return option.shortOpt;
			}
		}
		this.opterr = currentArg.substring(1);
		this.optind++;
		return '?';
	}

	private char nextLongOption(String currentArg) {
		char result = '?';
		String body = currentArg.substring(2);
		int eqIdx = body.indexOf('=');
		String name = (eqIdx >= 0) ? body.substring(0, eqIdx) : body;
		String value = (eqIdx >= 0) ? body.substring(eqIdx + 1) : null;

		for (LongOpt option : options) {
			if (option.longOpt == null || !option.longOpt.equals(name)) {
				continue;
			}
			this.optopt = "--" + option.longOpt;
			result = option.shortOpt;
			if (option.hasArg) {
				if (value != null && !value.isEmpty()) {
					this.optarg = value;
				} else {
					this.opterr = option.longOpt;
					this.optarg = null;
					result = (char) 255;
				}
			}
			break;
		}
		if (result == '?') {
			this.opterr = name;
		}
		optind++;
		return result;
	}

	public char nextOption() {
		this.optarg = null;
		this.opterr = null;

		if (this.optind >= this.args.length) {
			return 0;
		}

		String currentArg = this.args[this.optind];
		if (currentArg == null || "--".equals(currentArg)) {
			if ("--".equals(currentArg)) {
				this.optind++;
			}
			return 0;
		}

		if (currentArg.length() == 2 && currentArg.charAt(0) == '-' && isAlphaNum(currentArg.charAt(1))) {
			return nextShortOption(currentArg);
		}
		if (currentArg.length() > 3 && currentArg.startsWith("--") && isAlphaNum(currentArg.charAt(2))) {
			return nextLongOption(currentArg);
		}
		return 0;
	}

	private static boolean isAlphaNum(char ch) {
		return (ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z') || (ch >= '0' && ch <= '9');
	}

	public int optarg() {
		return Integer.parseInt(this.optarg);
	}

	public static void main(String[] args) {
		for (String arg : args) {
			System.out.print(arg + " ");
		}
		System.out.println();
		GetOpts test = new GetOpts(args,
				new LongOpt('a', "arg", true, "<arg>: con argumento <arg>"),
				new LongOpt('b', "beg", false, "     : sin argumento"),
				new LongOpt('c', null, false, "     : sin largo"));
		char opcion;

		while ((opcion = test.nextOption()) > 0) {
			switch (opcion) {
				case 'a' -> System.out.println("option [" + opcion + "](" + test.optopt + ") argument: " + test.optarg);
				case 'b' -> System.out.println("short and long without option: [" + opcion + "]" + test.optopt);
				case 'c' -> System.out.println("Special short only option [" + opcion + "]" + test.optopt);
				case 255 -> {
					System.out.println("Missing argument for " + test.opterr);
					System.exit(1);
				}
				default -> {
					System.err.println("Error processing " + test.opterr);
					System.exit(1);
				}
			}
		}
		for (int argIdx = test.optind; argIdx < args.length; argIdx++) {
			System.out.println("remaining " + args[argIdx]);
		}
		System.out.println();
		test.printHelp(System.out);
	}

	public void printHelp(PrintStream out) {
		int maxLong = 0;
		for (LongOpt lopt : this.options) {
			if (lopt.longOpt != null) {
				maxLong = Math.max(maxLong, lopt.longOpt.length());
			}
		}
		String longFormat = (maxLong != 0) ? String.format("--%%-%ds ", maxLong) : null;
		for (LongOpt lopt : this.options) {
			if (lopt.help != null) {
				out.printf("  -%c ", lopt.shortOpt);
				if (longFormat != null) {
					if (lopt.longOpt != null) {
						out.printf(longFormat, lopt.longOpt);
					} else {
						out.printf(String.format("%%%ds", maxLong + 3), "");
					}
				}
				out.println(lopt.help);
			}
		}
	}
}
