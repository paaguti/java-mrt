// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Represents the BGP LOCAL_PREF path attribute.
 */
public class LocalPref implements Attribute {
	protected final long localPref;

	public LocalPref(long localPref) {
		this.localPref = localPref;
	}

	LocalPref(byte[] buffer) throws AttributeException {
		Objects.requireNonNull(buffer, "buffer");
		if (buffer.length != 4) {
			throw new AttributeException("LOCAL_PREF attribute must be 4 bytes (got %d)", buffer.length);
		}
		this.localPref = RecordAccess.getU32(buffer, 0);
	}

	@Override
	public String toString() {
		return Long.toString(localPref);
	}

	public long getLocalPref() {
		return localPref;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		return ((LocalPref) o).localPref == this.localPref;
	}

	@Override
	public int hashCode() {
		return Long.hashCode(localPref);
	}
}
