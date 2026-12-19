// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.InetAddress;
import java.time.Instant;
import java.util.Date;
import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Represents a TABLE_DUMP (type 12) RIB entry.
 */
public class TableDump extends MRTRecord {

	protected Prefix prefix;
	protected InetAddress Peer = null;
	protected AS PeerAS = null;
	protected long origTime = 0;

	private String dumpString = null;

	protected Attributes attributes;
	protected ASPath asPath;

	protected int view;
	protected int sequence;
	protected int safi = MRTConstants.SAFI_UNICAST;
	protected long pathId = -1L;

	protected String type = "TABLE_DUMP";

	protected TableDump(int view,
			int sequence,
			Prefix prefix,
			long origTime,
			InetAddress peer,
			AS peerAs,
			Attributes attributes) {
		this(view, sequence, prefix, origTime, peer, peerAs, attributes, MRTConstants.SAFI_UNICAST);
	}

	protected TableDump(int view,
			int sequence,
			Prefix prefix,
			long origTime,
			InetAddress peer,
			AS peerAs,
			Attributes attributes,
			int safi) {
		this(view, sequence, prefix, origTime, peer, peerAs, attributes, safi,
				(prefix instanceof Nlri nlri) ? nlri.getPathId() : -1L);
	}

	protected TableDump(int view,
			int sequence,
			Prefix prefix,
			long origTime,
			InetAddress peer,
			AS peerAs,
			Attributes attributes,
			int safi,
			long pathId) {
		this.view = view;
		this.sequence = sequence;
		this.prefix = prefix;
		this.origTime = origTime;
		this.Peer = peer;
		this.PeerAS = peerAs;
		this.attributes = attributes;
		this.safi = safi;
		this.pathId = pathId;
		setAsPath();
	}

	TableDump(byte[] header, byte[] record, int subtype) throws Exception {
		super(header);
		Objects.requireNonNull(record, "record");

		int addrSize;
		if (subtype == MRTConstants.AFI_IPv4) {
			addrSize = 4;
		} else if (subtype == MRTConstants.AFI_IPv6) {
			addrSize = 16;
		} else {
			throw new BGPFileReaderException("Unknown TABLE_DUMP subtype: " + subtype);
		}

		int minLen = 2 + 2 + addrSize + 1 + 1 + 4 + addrSize + 2 + 2;
		if (record.length < minLen) {
			throw new BGPFileReaderException(
					"Truncated TABLE_DUMP record: " + record.length + " < " + minLen);
		}

		int decodeOffset = 0;
		view = RecordAccess.getU16(record, decodeOffset);
		decodeOffset += 2;
		sequence = RecordAccess.getU16(record, decodeOffset);
		decodeOffset += 2;

		byte[] base = RecordAccess.getBytes(record, decodeOffset, addrSize);
		decodeOffset += addrSize;
		this.prefix = new Prefix(base, RecordAccess.getU8(record, decodeOffset));
		decodeOffset++;
		decodeOffset++; // skip status
		this.origTime = RecordAccess.getU32(record, decodeOffset);
		decodeOffset += 4;
		this.Peer = InetAddress.getByAddress(RecordAccess.getBytes(record, decodeOffset, addrSize));
		decodeOffset += addrSize;
		this.PeerAS = new AS(RecordAccess.getU16(record, decodeOffset));
		decodeOffset += 2;
		int attrLength = RecordAccess.getU16(record, decodeOffset);
		decodeOffset += 2;
		if (decodeOffset + attrLength > record.length) {
			throw new BGPFileReaderException(
					"TABLE_DUMP attribute length " + attrLength + " exceeds record length " + record.length);
		}
		this.attributes = new Attributes(record, attrLength, decodeOffset, false);

		setAsPath();
	}

	private void setAsPath() {
		this.asPath = (this.attributes != null) ? this.attributes.getASPath() : null;
	}

	@Override
	public InetAddress getPeer() {
		return this.Peer;
	}

	@Override
	public AS getPeerAS() {
		return this.PeerAS;
	}

	@Override
	public Prefix getPrefix() {
		return this.prefix;
	}

	@Override
	public long getPathId() {
		return this.pathId;
	}

	public int getSafi() {
		return this.safi;
	}

	public boolean isMulticast() {
		return this.safi == MRTConstants.SAFI_MULTICAST;
	}

	public Date getOrigTime() {
		return new Date(this.origTime * 1000L);
	}

	public Instant getOrigInstant() {
		return Instant.ofEpochSecond(this.origTime);
	}

	@Override
	public long getTime() {
		return this.origTime;
	}

	public Attributes getAttributes() {
		return this.attributes;
	}

	public int getView() {
		return this.view;
	}

	public int getSequence() {
		return this.sequence;
	}

	@Override
	public String toString() {
		if (dumpString != null) {
			return dumpString;
		}
		String cleanPeer = (this.Peer != null) ? MRTConstants.ipAddressString(this.Peer) : "";
		StringBuilder sb = new StringBuilder(160);
		sb.append(this.type).append('|').append(this.origTime)
				.append("|B|").append(cleanPeer).append('|');
		if (this.PeerAS != null) {
			sb.append(this.PeerAS);
		}
		sb.append('|').append(this.prefix);
		if (this.pathId != -1L && !(this.prefix instanceof Nlri nlri && nlri.hasPathId())) {
			sb.append(':').append(this.pathId);
		}
		sb.append('|').append(this.attributes);
		dumpString = sb.toString();
		return dumpString;
	}

	public boolean matches(InetAddress addr) {
		return this.prefix != null && this.prefix.matches(addr);
	}

	@Override
	public boolean hasAsPathPrepend() {
		return this.asPath != null && this.asPath.hasAsPathPrepend();
	}

	@Override
	public ASPath getASPath() {
		return this.asPath;
	}

	public boolean isIPv4() {
		return prefix != null && prefix.isIPv4();
	}

	public boolean isIPv6() {
		return prefix != null && prefix.isIPv6();
	}

	@Override
	public TableDump toTableDump() {
		return this;
	}
}
