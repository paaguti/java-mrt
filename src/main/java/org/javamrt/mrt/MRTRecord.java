// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.InetAddress;
import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Base class for parsed MRT records and BGP events.
 */
public class MRTRecord {
	protected byte[] record;
	protected int type;
	protected int subtype;
	protected long time;
	protected long microseconds;

	public MRTRecord() {
	}

	protected MRTRecord(byte[] header) {
		initHeaderData(header);
	}

	public void setGeneric(byte[] header, byte[] record) {
		initHeaderData(header);
		this.record = (record != null) ? Arrays.copyOf(record, record.length) : null;
	}

	public final void setHeaderData(byte[] header) {
		initHeaderData(header);
	}

	private void initHeaderData(byte[] header) {
		Objects.requireNonNull(header, "header");
		if (header.length < 8) {
			throw new IllegalArgumentException("MRT header must be at least 8 bytes (got " + header.length + ")");
		}
		this.time = RecordAccess.getU32(header, 0);
		this.type = RecordAccess.getU16(header, 4);
		this.subtype = RecordAccess.getU16(header, 6);
	}

	public long getTime() {
		return this.time;
	}

	public long getMicroseconds() {
		return this.microseconds;
	}

	void setMicroseconds(long microseconds) {
		this.microseconds = microseconds;
	}

	public Instant getInstant() {
		return Instant.ofEpochSecond(this.time, this.microseconds * 1_000L);
	}

	public int getType() {
		return this.type;
	}

	public long getSubType() {
		return this.subtype;
	}

	public long getPathId() {
		return -1L;
	}

	public boolean hasPathId() {
		return getPathId() != -1L;
	}

	@Override
	public String toString() {
		return "MRT|" + this.time + "|" + this.type + "|" + this.subtype;
	}

	public boolean hasAsPathPrepend() {
		return false;
	}

	public Prefix getPrefix() {
		return null;
	}

	public InetAddress getPeer() {
		return null;
	}

	public ASPath getASPath() {
		return null;
	}

	public AS getPeerAS() {
		return null;
	}

	public TableDump toTableDump() {
		return null;
	}

	public Advertisement toAdvertisement() {
		return null;
	}

	public Withdraw toWithdraw() {
		return null;
	}
}
