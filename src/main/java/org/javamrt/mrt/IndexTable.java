// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Parses a TABLE_DUMP_V2 PEER_INDEX_TABLE record (RFC 6396 section 4.3.1).
 */
public class IndexTable {
	private final long collectorBgpId;
	private final byte[] viewName;
	private final long[] peerBgp;
	private final long[] peerAs;
	private final List<InetAddress> peerIp;
	private final int peerCount;

	IndexTable(byte[] record) throws BGPFileReaderException, UnknownHostException {
		Objects.requireNonNull(record, "record");
		if (record.length < 8) {
			throw new BGPFileReaderException("Truncated PEER_INDEX_TABLE: " + record.length + " bytes");
		}
		int offset = 0;
		this.collectorBgpId = RecordAccess.getU32(record, offset);
		offset += 4;
		int nameLength = RecordAccess.getU16(record, offset);
		offset += 2;
		if (offset + nameLength + 2 > record.length) {
			throw new BGPFileReaderException(
					"PEER_INDEX_TABLE view name length " + nameLength + " exceeds record length " + record.length);
		}
		this.viewName = RecordAccess.getBytes(record, offset, nameLength);
		offset += nameLength;

		this.peerCount = RecordAccess.getU16(record, offset);
		offset += 2;

		this.peerIp = new ArrayList<>(peerCount);
		this.peerBgp = new long[peerCount];
		this.peerAs = new long[peerCount];

		for (int i = 0; i < peerCount; i++) {
			if (offset >= record.length) {
				throw new BGPFileReaderException("PEER_INDEX_TABLE truncated at peer " + i);
			}
			int peerType = RecordAccess.getU8(record, offset++);
			int ipLen = ((peerType & 0x01) != 0) ? 16 : 4;
			int asLen = ((peerType & 0x02) != 0) ? 4 : 2;
			if (offset + 4 + ipLen + asLen > record.length) {
				throw new BGPFileReaderException("PEER_INDEX_TABLE truncated inside peer entry " + i);
			}
			this.peerBgp[i] = RecordAccess.getU32(record, offset);
			offset += 4;
			this.peerIp.add(InetAddress.getByAddress(RecordAccess.getBytes(record, offset, ipLen)));
			offset += ipLen;
			this.peerAs[i] = (asLen == 2)
					? RecordAccess.getU16(record, offset)
					: RecordAccess.getU32(record, offset);
			offset += asLen;
		}
	}

	public long getCollectorBgpId() {
		return collectorBgpId;
	}

	public int getPeerCount() {
		return peerCount;
	}

	public long[] getPeerBgp() {
		return Arrays.copyOf(peerBgp, peerBgp.length);
	}

	public long[] getPeerAs() {
		return Arrays.copyOf(peerAs, peerAs.length);
	}

	public List<InetAddress> getPeerIp() {
		return Collections.unmodifiableList(peerIp);
	}

	public byte[] getViewName() {
		return Arrays.copyOf(viewName, viewName.length);
	}
}
