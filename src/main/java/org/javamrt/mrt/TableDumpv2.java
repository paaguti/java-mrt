// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.InetAddress;

/**
 * Represents a TABLE_DUMP_V2 (type 13) RIB entry.
 *
 * @see TableDump
 * @author paag
 */
public class TableDumpv2 extends TableDump {
	protected TableDumpv2(int view,
			int sequence,
			Prefix prefix,
			long origTime,
			InetAddress peer,
			AS peerAs,
			Attributes attributes) {
		this(view, sequence, prefix, origTime, peer, peerAs, attributes, MRTConstants.SAFI_UNICAST);
	}

	protected TableDumpv2(int view,
			int sequence,
			Prefix prefix,
			long origTime,
			InetAddress peer,
			AS peerAs,
			Attributes attributes,
			int safi) {
		super(view, sequence, prefix, origTime, peer, peerAs, attributes, safi);
		this.type = "TABLE_DUMP2";
	}

	protected TableDumpv2(int view,
			int sequence,
			Prefix prefix,
			long origTime,
			InetAddress peer,
			AS peerAs,
			Attributes attributes,
			int safi,
			long pathId) {
		super(view, sequence, prefix, origTime, peer, peerAs, attributes, safi, pathId);
		this.type = "TABLE_DUMP2";
	}

	TableDumpv2(byte[] header, byte[] record, int subtype) throws Exception {
		super(header, record, subtype);
		this.type = "TABLE_DUMP2";
	}

	public TableDumpv2 toTableDumpv2() {
		return this;
	}
}
