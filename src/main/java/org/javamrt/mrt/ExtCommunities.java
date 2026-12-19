// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Represents the BGP EXTENDED_COMMUNITIES path attribute (RFC 4360 / RFC 5668).
 */
public class ExtCommunities implements Attribute {
	private final byte[] raw;
	private final String extCom;

	public ExtCommunities(byte[] buffer) throws AttributeException, UnknownHostException {
		this(Objects.requireNonNull(buffer, "buffer"), 0, buffer.length);
	}

	ExtCommunities(byte[] record, int offset, int length) throws AttributeException, UnknownHostException {
		Objects.requireNonNull(record, "record");
		Objects.checkFromIndexSize(offset, length, record.length);
		if (length == 0 || (length % 8) != 0) {
			throw new AttributeException(
					"EXT_COMMUNITIES attribute length %d must be a positive multiple of 8", length);
		}
		this.raw = Arrays.copyOfRange(record, offset, offset + length);

		StringBuilder sb = new StringBuilder();
		int end = offset + length;
		for (int pos = offset; pos < end; pos += 8) {
			if (pos > offset) {
				sb.append(' ');
			}
			int typeHigh = RecordAccess.getU8(record, pos) & 0x3f;
			int rawTypeHigh = RecordAccess.getU8(record, pos);
			int subType = RecordAccess.getU8(record, pos + 1);
			if (typeHigh == 0x00) {
				int as = RecordAccess.getU16(record, pos + 2);
				long number = RecordAccess.getU32(record, pos + 4);
				sb.append(as).append(':').append(number);
			} else if (typeHigh == 0x01) {
				String ip = InetAddress.getByAddress(RecordAccess.getBytes(record, pos + 2, 4)).getHostAddress();
				int number = RecordAccess.getU16(record, pos + 6);
				sb.append(ip).append(':').append(number);
			} else if (typeHigh == 0x02) {
				long as4 = RecordAccess.getU32(record, pos + 2);
				int number = RecordAccess.getU16(record, pos + 6);
				sb.append(new AS(as4)).append(':').append(number);
			} else {
				sb.append(String.format("0x%02x:%02x:", rawTypeHigh, subType));
				for (int j = 2; j < 8; j++) {
					sb.append(String.format("%02x", record[pos + j]));
				}
			}
		}
		this.extCom = sb.toString();
	}

	@Override
	public String toString() {
		return extCom;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o instanceof ExtCommunities other) {
			return Arrays.equals(this.raw, other.raw);
		}
		return false;
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(this.raw);
	}
}
