// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.utils;

import java.net.InetAddress;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Objects;

/**
 * Unsigned byte-wise comparator for IPv4 and IPv6 {@link InetAddress} instances.
 */
public class InetAddressComparator implements Comparator<InetAddress> {

	public static int compara(InetAddress ip1, InetAddress ip2) {
		Objects.requireNonNull(ip1, "ip1");
		Objects.requireNonNull(ip2, "ip2");
		byte[] a1 = ip1.getAddress();
		byte[] a2 = ip2.getAddress();
		if (a1.length != a2.length) {
			return Integer.compare(a1.length, a2.length);
		}
		return Arrays.compareUnsigned(a1, a2);
	}

	@Override
	public int compare(InetAddress ia1, InetAddress ia2) {
		return compara(ia1, ia2);
	}
}
