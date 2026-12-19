// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Represents the BGP AGGREGATOR or AS4_AGGREGATOR path attribute.
 */
public class Aggregator implements Attribute {
	protected int asSize = 2;
	protected AS aggregatorAS;
	protected InetAddress aggregatorIP;

	protected Aggregator() {
	}

	public Aggregator(byte[] buffer) throws AttributeException, UnknownHostException {
		this(Objects.requireNonNull(buffer, "buffer"), 0, buffer.length, 2);
	}

	public Aggregator(byte[] buffer, int size) throws AttributeException, UnknownHostException {
		this(Objects.requireNonNull(buffer, "buffer"), 0, buffer.length, size);
	}

	Aggregator(byte[] record, int offset, int length, int size)
			throws AttributeException, UnknownHostException {
		Objects.requireNonNull(record, "record");
		Objects.checkFromIndexSize(offset, length, record.length);
		if (size != 2 && size != 4) {
			throw new AttributeException("Aggregator AS size must be 2 or 4 (got %d)", size);
		}
		this.asSize = size;
		decode(record, offset, length);
	}

	private void decode(byte[] record, int offset, int len) throws AttributeException, UnknownHostException {
		if ((len - asSize != 4) && (len - asSize != 16)) {
			throw new AttributeException("Aggregator with %d bytes (must be %d or %d)",
					len, 4 + asSize, 16 + asSize);
		}
		long asn = (asSize == 2)
				? RecordAccess.getU16(record, offset)
				: RecordAccess.getU32(record, offset);
		aggregatorAS = new AS(asn);
		byte[] aip = RecordAccess.getBytes(record, offset + asSize, len - asSize);
		aggregatorIP = InetAddress.getByAddress(aip);
	}

	@Override
	public String toString() {
		return aggregatorAS + " " + aggregatorIP.getHostAddress();
	}

	public AS getAs() {
		return aggregatorAS;
	}

	public InetAddress getIP() {
		return aggregatorIP;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o instanceof Aggregator other) {
			return Objects.equals(this.aggregatorAS, other.aggregatorAS)
					&& Objects.equals(this.aggregatorIP, other.aggregatorIP);
		}
		return false;
	}

	@Override
	public int hashCode() {
		return Objects.hash(aggregatorAS, aggregatorIP);
	}
}
