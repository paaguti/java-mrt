// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Represents the historical BGP DPA (Destination Preference Attribute).
 */
public class Dpa implements Attribute {
	protected final int asNo;
	protected final long dpaValue;

	public Dpa(byte[] buffer) throws AttributeException {
		Objects.requireNonNull(buffer, "buffer");
		if (buffer.length != 6) {
			throw new AttributeException("DPA attribute must be 6 bytes (got %d)", buffer.length);
		}
		this.asNo = RecordAccess.getU16(buffer, 0);
		this.dpaValue = RecordAccess.getU32(buffer, 2);
	}

	@Override
	public String toString() {
		return asNo + ":" + dpaValue;
	}

	public int getAsNo() {
		return asNo;
	}

	public long getDpaValue() {
		return dpaValue;
	}

	public boolean equals(Dpa other) {
		return other != null && this.asNo == other.asNo && this.dpaValue == other.dpaValue;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o != null && o.getClass() == this.getClass()) {
			return equals((Dpa) o);
		}
		return false;
	}

	@Override
	public int hashCode() {
		return Objects.hash(asNo, dpaValue);
	}
}
