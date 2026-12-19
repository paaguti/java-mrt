// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Represents the BGP MULTI_EXIT_DISC (MED) path attribute.
 */
public class Med implements Attribute {
	protected final long med;

	public Med(long med) {
		this.med = med;
	}

	public Med(byte[] buffer) throws AttributeException {
		this(Objects.requireNonNull(buffer, "buffer"), 0, buffer.length);
	}

	Med(byte[] record, int offset, int length) throws AttributeException {
		Objects.requireNonNull(record, "record");
		Objects.checkFromIndexSize(offset, length, record.length);
		if (length != 4) {
			throw new AttributeException("MULTI_EXIT_DISC attribute must be 4 bytes (got %d)", length);
		}
		this.med = RecordAccess.getU32(record, offset);
	}

	@Override
	public String toString() {
		return Long.toString(med);
	}

	public long getMed() {
		return med;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		return ((Med) o).med == this.med;
	}

	@Override
	public int hashCode() {
		return Long.hashCode(med);
	}
}
