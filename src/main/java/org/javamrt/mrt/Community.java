// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.Arrays;
import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Represents the BGP COMMUNITIES path attribute (RFC 1997).
 */
public class Community implements Attribute {
	private static final long BGP_ATTR_COMMUNITY_NO_EXPORT = 0xFFFFFF01L;
	private static final long BGP_ATTR_COMMUNITY_NO_ADVERTISE = 0xFFFFFF02L;
	private static final long BGP_ATTR_COMMUNITY_NO_EXPORT_SUBCONFED = 0xFFFFFF03L;
	private static final long BGP_ATTR_COMMUNITY_NOPEER = 0xFFFFFF04L;

	private static final Community EMPTY = new Community();

	protected final byte[] community;
	private String cachedString;

	private Community() {
		this.community = null;
		this.cachedString = "";
	}

	public Community(byte[] buffer) throws AttributeException {
		this(Objects.requireNonNull(buffer, "buffer"), 0, buffer.length);
	}

	Community(byte[] record, int offset, int length) throws AttributeException {
		Objects.requireNonNull(record, "record");
		Objects.checkFromIndexSize(offset, length, record.length);
		if ((length % 4) != 0) {
			throw new AttributeException("COMMUNITY attribute length %d must be a multiple of 4", length);
		}
		this.community = Arrays.copyOfRange(record, offset, offset + length);
	}

	public static Community empty() {
		return EMPTY;
	}

	@Override
	public String toString() {
		if (cachedString != null) {
			return cachedString;
		}
		if (community == null || community.length == 0) {
			cachedString = "";
			return cachedString;
		}
		StringBuilder result = new StringBuilder();
		int len = community.length;
		for (int i = 0; i < len; i += 4) {
			long u32Community = RecordAccess.getU32(community, i);
			if (u32Community == BGP_ATTR_COMMUNITY_NO_EXPORT) {
				result.append("no_export");
			} else if (u32Community == BGP_ATTR_COMMUNITY_NO_ADVERTISE) {
				result.append("no_advertise");
			} else if (u32Community == BGP_ATTR_COMMUNITY_NO_EXPORT_SUBCONFED) {
				result.append("no_export_subconfed");
			} else if (u32Community == BGP_ATTR_COMMUNITY_NOPEER) {
				result.append("no_peer");
			} else {
				int comAS = RecordAccess.getU16(community, i);
				int comN = RecordAccess.getU16(community, i + 2);
				result.append(comAS).append(':').append(comN);
			}
			if (i + 4 != len) {
				result.append(' ');
			}
		}
		cachedString = result.toString();
		return cachedString;
	}

	public boolean equals(Community other) {
		if (other == null) {
			return false;
		}
		return Arrays.equals(this.community, other.community);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o instanceof Community other) {
			return equals(other);
		}
		return false;
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(this.community);
	}
}
