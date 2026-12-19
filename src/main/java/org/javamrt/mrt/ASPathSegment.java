// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Decodes a single AS_PATH / AS4_PATH segment.
 *
 * @author paag
 */
public class ASPathSegment {
	protected final List<AS> asSequence;
	private final int bLen;
	private final int type;

	public ASPathSegment(byte[] buffer, int offset, int asSize) throws AttributeException {
		this(Objects.requireNonNull(buffer, "buffer"), offset, buffer.length, asSize);
	}

	ASPathSegment(byte[] buffer, int offset, int end, int asSize) throws AttributeException {
		Objects.requireNonNull(buffer, "buffer");
		if (asSize != 2 && asSize != 4) {
			throw new AttributeException("Invalid AS size %d in ASPathSegment; must be 2 or 4", asSize);
		}
		if (offset < 0 || end > buffer.length || offset + 2 > end) {
			throw new AttributeException("Truncated ASPathSegment header at offset %d (end %d)",
					offset, end);
		}

		this.type = RecordAccess.getU8(buffer, offset);
		int count = RecordAccess.getU8(buffer, offset + 1);
		int byteLen = 2 + count * asSize;
		if (offset + byteLen > end) {
			throw new AttributeException(
					"Truncated ASPathSegment body: count=%d, asSize=%d at offset %d exceeds end %d",
					count, asSize, offset, end);
		}

		this.asSequence = new ArrayList<>(count);
		int pos = offset + 2;
		for (int i = 0; i < count; i++) {
			long asn = (asSize == 2)
					? RecordAccess.getU16(buffer, pos)
					: RecordAccess.getU32(buffer, pos);
			this.asSequence.add(new AS(asn));
			pos += asSize;
		}
		this.bLen = byteLen;
	}

	public int bLen() {
		return bLen;
	}

	public int bType() {
		return type;
	}

	public AS getAS() {
		if (this.asSequence.size() == 1) {
			return this.asSequence.getFirst();
		}
		return null;
	}

	public List<AS> getASList() {
		return this.asSequence;
	}

	@Override
	public String toString() {
		return this.asSequence.toString();
	}
}
