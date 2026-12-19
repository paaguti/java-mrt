// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.InetAddress;
import java.util.Comparator;
import java.util.Objects;

import org.javamrt.utils.InetAddressComparator;

/**
 * Base class for BGP4MP UPDATE events ({@link Advertisement} and {@link Withdraw}).
 */
public class Bgp4Update extends MRTRecord implements Comparable<Bgp4Update>, Comparator<Bgp4Update> {
	protected char updateType = '?';
	protected String updateStr = "BGP4MP";
	protected InetAddress peerIP = null;
	protected AS peerAS = new AS(0);
	protected Prefix prefix = null;
	protected Attributes updateAttr = null;
	protected long pathId = -1L;

	public Bgp4Update(byte[] header, InetAddress peerIP, AS peerAS,
			Prefix prefix, Attributes updateAttr) {
		super(header);
		this.peerIP = peerIP;
		this.peerAS = peerAS;
		this.prefix = prefix;
		this.updateAttr = updateAttr;
		this.pathId = (prefix instanceof Nlri nlri) ? nlri.getPathId() : -1L;
	}

	public Bgp4Update(byte[] header, InetAddress peerIP, AS peerAS,
			Prefix prefix) {
		this(header, peerIP, peerAS, prefix, null);
	}

	@Override
	public long getPathId() {
		return this.pathId;
	}

	@Override
	public String toString() {
		String peerString = (this.peerIP != null) ? MRTConstants.ipAddressString(this.peerIP) : "";
		StringBuilder sb = new StringBuilder(160);
		sb.append(this.updateStr)
				.append('|').append(this.time)
				.append('|').append(this.updateType)
				.append('|').append(peerString)
				.append('|').append(this.peerAS)
				.append('|').append(this.prefix);

		if (this.updateAttr != null) {
			sb.append('|').append(this.updateAttr);
		}
		return sb.toString();
	}

	public boolean isIPv4() {
		return this.prefix != null && this.prefix.isIPv4();
	}

	public boolean isIPv6() {
		return this.prefix != null && this.prefix.isIPv6();
	}

	@Override
	public Prefix getPrefix() {
		return this.prefix;
	}

	@Override
	public AS getPeerAS() {
		return this.peerAS;
	}

	@Override
	public InetAddress getPeer() {
		return this.peerIP;
	}

	@Override
	public ASPath getASPath() {
		if (this.updateAttr != null) {
			return this.updateAttr.getASPath();
		}
		return null;
	}

	@Override
	public boolean hasAsPathPrepend() {
		ASPath path = getASPath();
		return path != null && path.hasAsPathPrepend();
	}

	public Attributes getAttributes() {
		return this.updateAttr;
	}

	@Override
	public int compareTo(Bgp4Update other) {
		Objects.requireNonNull(other, "other");
		int result = this.prefix.compareTo(other.prefix);
		if (result == 0) {
			result = InetAddressComparator.compara(this.peerIP, other.peerIP);
			if (result == 0) {
				result = Long.compare(this.time, other.time);
			}
		}
		return result;
	}

	@Override
	public int compare(Bgp4Update o1, Bgp4Update o2) {
		return o1.compareTo(o2);
	}

	public boolean equals(Bgp4Update o) {
		if (o == null) {
			return false;
		}
		if (this.updateType == o.updateType
				&& this.time == o.time
				&& this.pathId == o.pathId
				&& Objects.equals(this.peerIP, o.peerIP)
				&& Objects.equals(this.prefix, o.prefix)) {
			if (this instanceof Advertisement) {
				return Objects.equals(this.updateAttr, o.updateAttr);
			}
			return true;
		}
		return false;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o instanceof Bgp4Update other) {
			return equals(other);
		}
		return false;
	}

	@Override
	public int hashCode() {
		int h = Objects.hash(updateType, time, pathId, peerIP, prefix);
		if (this instanceof Advertisement) {
			h = 31 * h + Objects.hashCode(updateAttr);
		}
		return h;
	}

	@Override
	public Advertisement toAdvertisement() {
		return null;
	}

	@Override
	public Withdraw toWithdraw() {
		return null;
	}
}
