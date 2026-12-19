// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.InetAddress;
import java.util.Objects;

import org.javamrt.utils.InetAddressComparator;

/**
 * Represents a BGP peer identified by its AS number and IP address.
 */
public class Peer implements Comparable<Peer> {
	public final AS as;
	public final InetAddress ip;

	public Peer(AS as, InetAddress ip) {
		this.as = Objects.requireNonNull(as, "as");
		this.ip = Objects.requireNonNull(ip, "ip");
	}

	public Peer(InetAddress ip, AS as) {
		this(as, ip);
	}

	public AS getAs() {
		return as;
	}

	public InetAddress getIp() {
		return ip;
	}

	@Override
	public int compareTo(Peer o) {
		Objects.requireNonNull(o, "o");
		int result = this.as.compareTo(o.as);
		if (result == 0) {
			result = InetAddressComparator.compara(this.ip, o.ip);
		}
		return result;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o instanceof Peer other) {
			return this.as.equals(other.as) && this.ip.equals(other.ip);
		}
		return false;
	}

	@Override
	public int hashCode() {
		return Objects.hash(as, ip);
	}

	@Override
	public String toString() {
		return MRTConstants.ipAddressString(ip) + " (" + as + ")";
	}
}
