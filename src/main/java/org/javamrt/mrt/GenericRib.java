// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.InetAddress;

/**
 * Represents a TABLE_DUMP_V2 RIB_GENERIC or RIB_GENERIC_ADDPATH entry (RFC 6396 / RFC 8050).
 */
public class GenericRib extends TableDumpv2 {
	private final int afi;

	public GenericRib() {
		super(0, 0, null, 0L, null, null, null, 0);
		this.afi = 0;
	}

	protected GenericRib(int view,
			int sequence,
			int afi,
			int safi,
			Prefix prefix,
			long origTime,
			InetAddress peer,
			AS peerAs,
			Attributes attributes) {
		this(view, sequence, afi, safi, prefix, origTime, peer, peerAs, attributes,
				(prefix instanceof Nlri nlri) ? nlri.getPathId() : -1L);
	}

	protected GenericRib(int view,
			int sequence,
			int afi,
			int safi,
			Prefix prefix,
			long origTime,
			InetAddress peer,
			AS peerAs,
			Attributes attributes,
			long pathId) {
		super(view, sequence, prefix, origTime, peer, peerAs, attributes, safi, pathId);
		this.afi = afi;
	}

	public int getAfi() {
		return afi;
	}

	@Override
	public String toString() {
		if (prefix == null) {
			return "GENERIC_RIB|uninitialized";
		}
		return super.toString();
	}
}
