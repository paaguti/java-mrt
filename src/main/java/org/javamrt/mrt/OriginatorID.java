// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Represents the BGP ORIGINATOR_ID path attribute (RFC 4456).
 */
public class OriginatorID implements Attribute {
	protected final long id;

	OriginatorID(byte[] buffer) throws AttributeException {
		this(Objects.requireNonNull(buffer, "buffer"), 0, buffer.length);
	}

	OriginatorID(byte[] record, int offset, int length) throws AttributeException {
		Objects.requireNonNull(record, "record");
		Objects.checkFromIndexSize(offset, length, record.length);
		if (length != 4) {
			throw new AttributeException("ORIGINATOR_ID attribute must be 4 bytes (got %d)", length);
		}
		this.id = RecordAccess.getU32(record, offset);
	}

	@Override
	public String toString() {
		return Long.toString(id);
	}

	public long originatorId() {
		return id;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		return ((OriginatorID) o).id == this.id;
	}

	@Override
	public int hashCode() {
		return Long.hashCode(id);
	}
}
