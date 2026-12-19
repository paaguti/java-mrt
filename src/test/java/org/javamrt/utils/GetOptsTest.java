package org.javamrt.utils;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import org.junit.jupiter.api.Test;

class GetOptsTest {

	@Test
	void parsesShortOptionsAndArguments() {
		GetOpts opts = new GetOpts(new String[]{"-4", "-p", "192.0.2.1", "-n", "123", "file.mrt"}, "46p:n:");
		assertEquals('4', opts.nextOption());
		assertEquals('p', opts.nextOption());
		assertEquals("192.0.2.1", opts.optarg);
		assertEquals('n', opts.nextOption());
		assertEquals(123, opts.optarg());
		assertEquals(0, opts.nextOption());
		assertEquals(5, opts.optind);
	}

	@Test
	void parsesLongOptionsUnknownMissingAndEndMarker() {
		GetOpts opts = new GetOpts(
				new String[]{"--arg=val+1", "--beg", "--missing", "--unknown", "--", "-4"},
				new LongOpt('a', "arg", true, "argument"),
				new LongOpt('b', "beg", false, "flag"),
				new LongOpt('m', "missing", true, "needs arg"),
				new LongOpt('c', null, false, "short only"));

		assertEquals('a', opts.nextOption());
		assertEquals("val+1", opts.optarg);
		assertEquals('b', opts.nextOption());
		assertEquals((char) 255, opts.nextOption());
		assertEquals("missing", opts.opterr);
		assertEquals('?', opts.nextOption());
		assertEquals("unknown", opts.opterr);
		assertEquals(0, opts.nextOption());
		assertEquals(5, opts.optind);

		ByteArrayOutputStream help = new ByteArrayOutputStream();
		opts.printHelp(new PrintStream(help));
		String helpStr = help.toString();
		assertTrue(helpStr.contains("--arg"));
		assertTrue(helpStr.contains("-c"));
	}

	@Test
	void unknownAndMissingShortOptionsAdvanceOptind() {
		GetOpts opts = new GetOpts(new String[]{"-z", "-p"}, "p:");
		assertEquals('?', opts.nextOption());
		assertEquals("z", opts.opterr);
		assertEquals((char) 255, opts.nextOption());
		assertEquals("p", opts.opterr);
		assertEquals(0, opts.nextOption());
	}
}
