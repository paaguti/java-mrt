// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.InetAddress;

/**
 * Represents a BGP4MP route advertisement event.
 */
public class Advertisement extends Bgp4Update {

	public Advertisement(byte[] header, InetAddress peerIP, AS peerAS, Prefix prefix, Attributes updateAttr) {
		super(header, peerIP, peerAS, prefix, updateAttr);
		this.updateType = 'A';
	}

	@Override
	public boolean isIPv4() {
		return this.prefix != null && this.prefix.isIPv4();
	}

	@Override
	public boolean isIPv6() {
		return this.prefix != null && this.prefix.isIPv6();
	}

	public String getCommunity() {
		if (this.updateAttr == null) {
			return "";
		}
		return this.updateAttr.getCommunity().toString();
	}

	public long getMed() {
		if (this.updateAttr == null) {
			return 0;
		}
		return this.updateAttr.getMed().getMed();
	}

	@Override
	public Advertisement toAdvertisement() {
		return this;
	}
}
