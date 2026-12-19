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
 * Represents the BGP NEXT_HOP path attribute.
 */
public class NextHop implements Attribute {

	private static final InetAddress DEFAULT_PLACEHOLDER;

	static {
		try {
			DEFAULT_PLACEHOLDER = InetAddress.getByAddress(new byte[]{(byte) 255, (byte) 255, (byte) 255, (byte) 255});
		} catch (UnknownHostException e) {
			throw new ExceptionInInitializerError(e);
		}
	}

	protected final InetAddress nextHopIA;

	public NextHop() {
		this.nextHopIA = DEFAULT_PLACEHOLDER;
	}

	public NextHop(byte[] buffer) throws AttributeException, UnknownHostException {
		this(Objects.requireNonNull(buffer, "buffer"), 0, buffer.length);
	}

	NextHop(byte[] record, int offset, int length) throws AttributeException, UnknownHostException {
		Objects.requireNonNull(record, "record");
		Objects.checkFromIndexSize(offset, length, record.length);
		if (length != 4 && length != 16) {
			throw new AttributeException("Invalid NEXT_HOP length %d (must be 4 or 16)", length);
		}
		this.nextHopIA = InetAddress.getByAddress(RecordAccess.getBytes(record, offset, length));
	}

	public NextHop(InetAddress nextHopIA) {
		this.nextHopIA = Objects.requireNonNull(nextHopIA, "Initialising nextHop with null pointer");
	}

	public InetAddress getRaw() {
		return nextHopIA;
	}

	@Override
	public String toString() {
		if (this.nextHopIA == null) {
			return null;
		}
		return MRTConstants.ipAddressString(nextHopIA);
	}

	public boolean isDefault() {
		byte[] buffer = this.nextHopIA.getAddress();
		for (byte b : buffer) {
			if (b != 0) {
				return false;
			}
		}
		return true;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		return this.nextHopIA.equals(((NextHop) o).nextHopIA);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(this.nextHopIA);
	}
}
