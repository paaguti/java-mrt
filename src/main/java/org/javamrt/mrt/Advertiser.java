// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Represents the deprecated BGP ADVERTISER path attribute (RFC 1863).
 */
public class Advertiser implements Attribute {
	protected final int version;
	protected final int clusterId;

	public Advertiser(byte[] buffer) throws AttributeException {
		Objects.requireNonNull(buffer, "buffer");
		if (buffer.length < 3) {
			throw new AttributeException("ADVERTISER attribute must be at least 3 bytes (got %d)", buffer.length);
		}
		this.version = RecordAccess.getU8(buffer, 0);
		this.clusterId = RecordAccess.getU16(buffer, 1);
	}

	@Override
	public String toString() {
		return version + ":" + clusterId;
	}

	public int getVersion() {
		return version;
	}

	public int getClusterId() {
		return clusterId;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o instanceof Advertiser other) {
			return other.version == this.version && other.clusterId == this.clusterId;
		}
		return false;
	}

	@Override
	public int hashCode() {
		return Objects.hash(version, clusterId);
	}
}
