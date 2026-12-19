// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.javamrt.utils.Debug;
import org.javamrt.utils.RecordAccess;

/**
 * Decodes BGP MP_REACH_NLRI (RFC 4760 / RFC 2545).
 */
public class MpReach implements Attribute {
	private final int afi;
	private final int safi;
	private final List<InetAddress> nextHop = new ArrayList<>(2);
	private final List<Nlri> nlriList = new ArrayList<>();

	MpReach(byte[] buffer, boolean addPath)
			throws AttributeException, BGPFileReaderException, PrefixMaskException, UnknownHostException {
		this(Objects.requireNonNull(buffer, "buffer"), 0, buffer.length, addPath);
	}

	MpReach(byte[] record, int start, int length, boolean addPath)
			throws AttributeException, BGPFileReaderException, PrefixMaskException, UnknownHostException {
		Objects.requireNonNull(record, "record");
		Objects.checkFromIndexSize(start, length, record.length);
		if (length < 4) {
			throw new AttributeException("MP_REACH buffer too short: %d bytes", length);
		}
		int end = start + length;

		this.afi = RecordAccess.getU16(record, start);
		this.safi = RecordAccess.getU8(record, start + 2);
		int nextHopLen = RecordAccess.getU8(record, start + 3);

		if (Debug.compileDebug) {
			Debug.printf("ATTRIBUTE_MP_REACH: AFI = 0x%04x,SAFI=0x%02x,NHL=%d%n", afi, safi, nextHopLen);
			RecordAccess.dump(Debug.debugStream, record, start, length);
		}

		if (afi > MRTConstants.AFI_MAX || nextHopLen == 0) {
			return;
		}

		int offset = start + 4;
		if (offset + nextHopLen > end) {
			throw new AttributeException(
					"MP_REACH nextHopLen %d exceeds buffer length %d", nextHopLen, length);
		}

		int nhl = (afi == MRTConstants.AFI_IPv6 && nextHopLen == 32) ? 16 : nextHopLen;
		if (nhl != 4 && nhl != 16) {
			throw new AttributeException("MP_REACH invalid next-hop length: %d", nextHopLen);
		}

		nextHop.add(InetAddress.getByAddress(RecordAccess.getBytes(record, offset, nhl)));
		offset += nhl;
		if (nextHopLen == 32) {
			nextHop.add(InetAddress.getByAddress(RecordAccess.getBytes(record, offset, nhl)));
			offset += nhl;
		}

		if (offset >= end) {
			throw new AttributeException("MP_REACH truncated before SNPA count");
		}

		int snpaNo = RecordAccess.getU8(record, offset++);
		for (int i = 0; i < snpaNo; i++) {
			if (offset >= end) {
				throw new AttributeException("MP_REACH truncated inside SNPA list");
			}
			int snpaLen = RecordAccess.getU8(record, offset++);
			if (offset + snpaLen > end) {
				throw new AttributeException("MP_REACH SNPA length %d exceeds buffer", snpaLen);
			}
			offset += snpaLen;
		}

		while (offset < end) {
			Nlri base = new Nlri(record, offset, end, afi, addPath);
			offset += base.getOffset();
			nlriList.add(base);
		}
	}

	public int getAfi() {
		return afi;
	}

	public int getSafi() {
		return safi;
	}

	public List<Nlri> getNlri() {
		return Collections.unmodifiableList(nlriList);
	}

	public List<InetAddress> getNextHops() {
		return Collections.unmodifiableList(nextHop);
	}

	@Override
	public String toString() {
		StringBuilder result = new StringBuilder();
		for (InetAddress ia : nextHop) {
			result.append(" NEXT HOP:").append(ia.getHostAddress());
		}
		for (Nlri nlri : nlriList) {
			result.append(" NRLI:").append(nlri);
		}
		return result.toString();
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o instanceof MpReach other) {
			return afi == other.afi && safi == other.safi
					&& nextHop.equals(other.nextHop)
					&& nlriList.equals(other.nlriList);
		}
		return false;
	}

	@Override
	public int hashCode() {
		return Objects.hash(afi, safi, nextHop, nlriList);
	}
}
