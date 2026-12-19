// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Represents the BGP ORIGIN path attribute (IGP, EGP, or INCOMPLETE).
 */
public class AttrOrigin implements Attribute {
	private static final int ORIGIN_IGP = 0;
	private static final int ORIGIN_EGP = 1;

	protected final int attrOrigin;

	public AttrOrigin(byte[] buffer) throws AttributeException {
		this(Objects.requireNonNull(buffer, "buffer"), 0, buffer.length);
	}

	AttrOrigin(byte[] record, int offset, int length) throws AttributeException {
		Objects.requireNonNull(record, "record");
		Objects.checkFromIndexSize(offset, length, record.length);
		if (length != 1) {
			throw new AttributeException("ORIGIN attribute must be 1 byte (got %d)", length);
		}
		this.attrOrigin = RecordAccess.getU8(record, offset);
	}

	public int getAttrOrigin() {
		return attrOrigin;
	}

	@Override
	public String toString() {
		return switch (this.attrOrigin) {
			case ORIGIN_IGP -> "IGP";
			case ORIGIN_EGP -> "EGP";
			default -> "INCOMPLETE";
		};
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o instanceof AttrOrigin other) {
			return other.attrOrigin == this.attrOrigin;
		}
		return false;
	}

	@Override
	public int hashCode() {
		return Integer.hashCode(attrOrigin);
	}
}
