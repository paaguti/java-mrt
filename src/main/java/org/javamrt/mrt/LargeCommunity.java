// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.Arrays;
import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Represents the BGP LARGE_COMMUNITIES path attribute (RFC 8092).
 */
public class LargeCommunity implements Attribute {
	private static final LargeCommunity EMPTY = new LargeCommunity();

	private final byte[] raw;
	private final String cachedString;

	private LargeCommunity() {
		this.raw = null;
		this.cachedString = "";
	}

	public LargeCommunity(byte[] buffer) throws AttributeException {
		this(Objects.requireNonNull(buffer, "buffer"), 0, buffer.length);
	}

	LargeCommunity(byte[] record, int offset, int length) throws AttributeException {
		Objects.requireNonNull(record, "record");
		Objects.checkFromIndexSize(offset, length, record.length);
		if ((length % 12) != 0) {
			throw new AttributeException(
					"LARGE_COMMUNITY attribute length %d must be a multiple of 12", length);
		}
		this.raw = Arrays.copyOfRange(record, offset, offset + length);
		this.cachedString = format(record, offset, length);
	}

	public static LargeCommunity empty() {
		return EMPTY;
	}

	private static String format(byte[] buf, int offset, int length) {
		if (length == 0) {
			return "";
		}
		StringBuilder sb = new StringBuilder(length * 2);
		int end = offset + length;
		for (int i = offset; i < end; i += 12) {
			if (i > offset) {
				sb.append(' ');
			}
			long globalAdmin = RecordAccess.getU32(buf, i);
			long localData1 = RecordAccess.getU32(buf, i + 4);
			long localData2 = RecordAccess.getU32(buf, i + 8);
			sb.append(globalAdmin).append(':').append(localData1).append(':').append(localData2);
		}
		return sb.toString();
	}

	public int size() {
		return (raw == null) ? 0 : (raw.length / 12);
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
		if (o instanceof LargeCommunity other) {
			return Arrays.equals(this.raw, other.raw);
		}
		return false;
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(this.raw);
	}
}
