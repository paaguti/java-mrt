// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Decodes BGP MP_UNREACH_NLRI (RFC 4760).
 */
public class MpUnReach implements Attribute {
	private final int afi;
	private final int safi;
	private final List<Nlri> nlriList = new ArrayList<>();
	private final String cachedString;

	MpUnReach(byte[] buffer, boolean addPath)
			throws AttributeException, BGPFileReaderException, PrefixMaskException {
		this(Objects.requireNonNull(buffer, "buffer"), 0, buffer.length, addPath);
	}

	MpUnReach(byte[] record, int start, int length, boolean addPath)
			throws AttributeException, BGPFileReaderException, PrefixMaskException {
		Objects.requireNonNull(record, "record");
		Objects.checkFromIndexSize(start, length, record.length);
		if (length < 3) {
			throw new AttributeException("MP_UNREACH buffer too short: %d bytes", length);
		}

		int offset = start;
		int end = start + length;
		this.afi = RecordAccess.getU16(record, offset);
		offset += 2;
		this.safi = RecordAccess.getU8(record, offset++);

		StringBuilder sb = new StringBuilder();
		while (end > offset) {
			Nlri base = new Nlri(record, offset, end, afi, addPath);
			offset += base.getOffset();
			nlriList.add(base);
			sb.append(base).append(' ');
		}
		this.cachedString = sb.toString();
	}

	public int getAfi() {
		return afi;
	}

	public int getSafi() {
		return safi;
	}

	public List<Nlri> getNlri() {
		return Collections.unmodifiableList(nlriList);
	}

	@Override
	public String toString() {
		return cachedString;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o instanceof MpUnReach other) {
			return afi == other.afi && safi == other.safi && nlriList.equals(other.nlriList);
		}
		return false;
	}

	@Override
	public int hashCode() {
		return Objects.hash(afi, safi, nlriList);
	}
}
