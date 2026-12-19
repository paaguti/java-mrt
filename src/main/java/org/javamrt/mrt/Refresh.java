// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Represents a BGP ROUTE-REFRESH message (RFC 2918) inside a BGP4MP record.
 */
public class Refresh extends MRTRecord {
	private final int afi;
	private final int safi;

	public Refresh(byte[] header, byte[] record) throws BGPFileReaderException {
		super(header);
		Objects.requireNonNull(record, "record");
		if (record.length < 4) {
			throw new BGPFileReaderException(
					"Truncated ROUTE-REFRESH message: " + record.length + " bytes");
		}
		this.afi = RecordAccess.getU16(record, 0);
		this.safi = RecordAccess.getU8(record, 3);
	}

	public int getAfi() {
		return afi;
	}

	public int getSafi() {
		return safi;
	}

	@Override
	public String toString() {
		return "BGP4MP|" + this.time + "|REFRESH|" + this.afi + "|" + this.safi;
	}
}
