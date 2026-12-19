// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * IPv4/IPv6 address, mask length, and optional ADD-PATH identifier extractor from BGP NLRI fields.
 */
public class Nlri extends Prefix {
	private final int bytes;
	protected final long pathId;

	public Nlri(byte[] record, int offset, int afi, boolean addPath)
			throws BGPFileReaderException, PrefixMaskException {
		this(Objects.requireNonNull(record, "record"), offset, record.length, afi, addPath);
	}

	Nlri(byte[] record, int offset, int end, int afi, boolean addPath)
			throws BGPFileReaderException, PrefixMaskException {
		Objects.requireNonNull(record, "record");
		if (offset < 0 || end > record.length || offset > end) {
			throw new BGPFileReaderException("NLRI: invalid bounds offset=" + offset + ", end=" + end);
		}

		int pos = offset;
		long parsedPathId = -1;
		if (addPath) {
			if (pos + 4 > end) {
				throw new BGPFileReaderException("NLRI: truncated ADD-PATH ID at offset " + pos);
			}
			parsedPathId = RecordAccess.getU32(record, pos);
			pos += 4;
		}

		int addrLen;
		if (afi == MRTConstants.AFI_IPv4) {
			addrLen = 4;
		} else if (afi == MRTConstants.AFI_IPv6) {
			addrLen = 16;
		} else {
			throw new BGPFileReaderException("NLRI: unknown Address Family: " + afi);
		}

		if (pos >= end) {
			throw new BGPFileReaderException("NLRI: truncated prefix length at offset " + pos);
		}

		int maskLen = RecordAccess.getU8(record, pos++);
		if (maskLen > addrLen * 8) {
			throw new BGPFileReaderException(
					"NLRI: invalid prefix length " + maskLen + " for AFI " + afi);
		}

		int prefixBytes = (maskLen > 0) ? ((maskLen - 1) / 8 + 1) : 0;
		if (pos + prefixBytes > end) {
			throw new BGPFileReaderException(
					"NLRI: truncated prefix bytes (" + prefixBytes + " needed at offset " + pos + ")");
		}

		byte[] addr = new byte[addrLen];
		System.arraycopy(record, pos, addr, 0, prefixBytes);

		this.bytes = prefixBytes;
		this.pathId = parsedPathId;
		super(addr, maskLen);
	}

	public Prefix toPrefix() {
		return this;
	}

	@Override
	public String toString() {
		String string = super.toString();
		if (pathId != -1) {
			return string + ":" + pathId;
		}
		return string;
	}

	public int getOffset() {
		int offset = (pathId != -1) ? 4 : 0;
		return offset + this.bytes + 1;
	}

	public long getPathId() {
		return pathId;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!super.equals(o)) {
			return false;
		}
		if (o instanceof Nlri other) {
			return this.pathId == other.pathId;
		}
		return this.pathId == -1;
	}

	@Override
	public int hashCode() {
		int h = super.hashCode();
		return (pathId == -1) ? h : (31 * h + Long.hashCode(pathId));
	}
}
