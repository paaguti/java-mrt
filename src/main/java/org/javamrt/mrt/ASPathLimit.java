// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Represents the historical AS_PATHLIMIT path attribute (draft-ietf-idr-as-pathlimit-03).
 */
public class ASPathLimit implements Attribute {
	protected final int limit;
	protected final AS origAS;

	public ASPathLimit(byte[] buffer) throws AttributeException {
		Objects.requireNonNull(buffer, "buffer");
		if (buffer.length != 5) {
			throw new AttributeException("AS_PATH Limit attribute length (%d != 5)", buffer.length);
		}
		this.limit = RecordAccess.getU8(buffer, 0);
		this.origAS = new AS(RecordAccess.getBytes(buffer, 1, 4));
	}

	@Override
	public String toString() {
		return "ASPath_LIMIT " + this.limit + " by " + this.origAS;
	}

	public int getLimit() {
		return this.limit;
	}

	public AS getLimitAS() {
		return this.origAS;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o instanceof ASPathLimit a) {
			return this.limit == a.limit && Objects.equals(this.origAS, a.origAS);
		}
		return false;
	}

	@Override
	public int hashCode() {
		return Objects.hash(limit, origAS);
	}
}
