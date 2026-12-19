// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.Arrays;
import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Represents the historical BGP CLUSTER_ID / RCID attribute.
 */
public class ClusterId implements Attribute {
	protected final int[] rcid;
	private String clusterId;

	public ClusterId(byte[] buffer) throws AttributeException {
		this(Objects.requireNonNull(buffer, "buffer"), 0, buffer.length);
	}

	ClusterId(byte[] record, int offset, int length) throws AttributeException {
		Objects.requireNonNull(record, "record");
		Objects.checkFromIndexSize(offset, length, record.length);
		if (length == 0 || (length % 2) != 0) {
			throw new AttributeException("CLUSTER_ID attribute length %d must be positive and even", length);
		}
		this.rcid = new int[length / 2];
		for (int i = 0; i < rcid.length; i++) {
			rcid[i] = RecordAccess.getU16(record, offset + i * 2);
		}
	}

	@Override
	public String toString() {
		if (clusterId != null) {
			return clusterId;
		}
		StringBuilder sb = new StringBuilder();
		sb.append(rcid[0]);
		for (int i = 1; i < rcid.length; i++) {
			sb.append(':').append(rcid[i]);
		}
		clusterId = sb.toString();
		return clusterId;
	}

	public boolean equals(ClusterId other) {
		return other != null && Arrays.equals(this.rcid, other.rcid);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o instanceof ClusterId other) {
			return equals(other);
		}
		return false;
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(rcid);
	}
}
