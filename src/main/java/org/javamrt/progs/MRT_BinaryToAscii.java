// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.progs;

import java.io.BufferedWriter;
import java.io.FileNotFoundException;
import java.io.OutputStreamWriter;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;

import org.javamrt.mrt.AS;
import org.javamrt.mrt.ASPath;
import org.javamrt.mrt.BGPFileReader;
import org.javamrt.mrt.Bgp4Update;
import org.javamrt.mrt.KeepAlive;
import org.javamrt.mrt.MRTRecord;
import org.javamrt.mrt.Notification;
import org.javamrt.mrt.Open;
import org.javamrt.mrt.Prefix;
import org.javamrt.mrt.PrefixMaskException;
import org.javamrt.mrt.RFC4893Exception;
import org.javamrt.mrt.StateChange;
import org.javamrt.mrt.TableDump;
import org.javamrt.utils.Debug;
import org.javamrt.utils.GetOpts;

/**
 * CLI utility that converts binary MRT dumps to machine-readable ASCII records.
 */
public class MRT_BinaryToAscii {

	private static final int OUTPUT_BUFFER_BYTES = 64 * 1024;

	private Prefix prefix = null;
	private InetAddress peer = null;
	private AS originator = null;
	private AS traverses = null;
	private boolean showIPv4 = true;
	private boolean showIPv6 = true;
	private boolean printRFC4893violations = false;

	public static void main(String[] args) {
		int exitCode = new MRT_BinaryToAscii().run(args, System.out, System.err);
		if (exitCode != 0) {
			System.exit(exitCode);
		}
	}

	public int run(String[] args, PrintStream out, PrintStream err) {
		String optSpec = Debug.compileDebug ? "46DhmP:p:o:t:v" : "46hmP:p:o:t:v";
		GetOpts opts = new GetOpts(args, optSpec);

		boolean oldall = false;
		char opcion;

		while ((opcion = opts.nextOption()) != 0) {
			try {
				switch (opcion) {
					case '4' -> {
						if (showIPv4 && showIPv6) {
							showIPv6 = false;
						} else {
							return usage(err, 1);
						}
					}
					case '6' -> {
						if (showIPv4 && showIPv6) {
							showIPv4 = false;
						} else {
							return usage(err, 1);
						}
					}
					case 'D' -> Debug.setDebug(true);
					case 'm' -> oldall = true;
					case 'p' -> peer = InetAddress.getByName(opts.optarg);
					case 'P' -> prefix = Prefix.parseString(opts.optarg);
					case 'v' -> printRFC4893violations = true;
					case 'o' -> originator = AS.parseString(opts.optarg);
					case 't' -> traverses = AS.parseString(opts.optarg);
					case 'h' -> {
						return usage(err, 0);
					}
					default -> {
						return usage(err, 1);
					}
				}
			} catch (UnknownHostException | PrefixMaskException e) {
				e.printStackTrace(err);
				return 1;
			} catch (Exception e) {
				e.printStackTrace(err);
				return 1;
			}
		}

		if (args.length == opts.optind) {
			return usage(err, 0);
		}

		PrintWriter writer = new PrintWriter(
				new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8), OUTPUT_BUFFER_BYTES));

		for (int arg = opts.optind; arg < args.length; arg++) {
			try (BGPFileReader in = new BGPFileReader(args[arg])) {
				while (!in.eof()) {
					try {
						MRTRecord record = in.readNext();
						if (record == null) {
							break;
						}
						if (record instanceof Open
								|| record instanceof KeepAlive
								|| record instanceof Notification) {
							continue;
						}
						if (record instanceof StateChange) {
							if (oldall && checkPeer(record)) {
								writer.println(record.toString());
							}
							continue;
						}
						if ((record instanceof TableDump) || (record instanceof Bgp4Update)) {
							Prefix recPrefix = record.getPrefix();
							if (recPrefix != null) {
								if (!showIPv4 && recPrefix.isIPv4()) {
									continue;
								}
								if (!showIPv6 && recPrefix.isIPv6()) {
									continue;
								}
							}
							if (!checkPrefix(record) || !checkPeer(record) || !checkASPath(record)) {
								continue;
							}
							writer.println(record.toString());
						}
					} catch (RFC4893Exception rfce) {
						if (printRFC4893violations) {
							err.println(rfce.toString());
						}
					} catch (Exception e) {
						e.printStackTrace(err);
					}
				}
			} catch (FileNotFoundException e) {
				out.println("File not found: " + args[arg]);
			} catch (Exception ex) {
				err.println("Exception caught when reading " + args[arg]);
				ex.printStackTrace(err);
			}
		}
		writer.flush();
		return 0;
	}

	private static int usage(PrintStream ps, int retval) {
		ps.println("MRT_BinaryToAscii <options> f1 ...");
		ps.println("  -h        print this help message");
		ps.println("  -m        legacy compatibility wth MRT: include all records");
		ps.println("  -4        print IPv4 prefixes only");
		ps.println("  -6        print IPv6 prefixes only");
		ps.println("  -p peer   print updates from a specific peer only");
		ps.println("  -P prefix print updates for a specific prefix only");
		if (Debug.compileDebug) {
			ps.println("  -D        enable debugging");
		}
		ps.println("  -v        print RFC4893 violations to stderr");
		ps.println("  -o as     print updates generated by one AS only");
		ps.println("  -t as     print updates where AS is in ASPATH");
		ps.println("         -4 and -6 together are not allowed");
		ps.println(" f1 ... are filenames or URL's");
		ps.println(" Use URL's according to the server's policies");
		ps.println(" Only prints records in machine readable format\n");
		return retval;
	}

	private boolean checkPrefix(MRTRecord mrt) {
		return prefix == null || prefix.equals(mrt.getPrefix());
	}

	private boolean checkPeer(MRTRecord mrt) {
		return peer == null || peer.equals(mrt.getPeer());
	}

	private boolean checkASPath(MRTRecord mrt) {
		if (originator == null && traverses == null) {
			return true;
		}
		ASPath asPath = mrt.getASPath();
		if (asPath == null) {
			return false;
		}
		if (originator == null) {
			return asPath.contains(traverses);
		}
		return originator.equals(asPath.generator());
	}
}
