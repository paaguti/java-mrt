// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Objects;

/**
 * Represents an IPv4 or IPv6 CIDR prefix.
 */
public class Prefix implements Comparable<Prefix>, Comparator<Prefix> {

	private static final int INET4_ADDR_LEN = 4;
	private static final int INET6_ADDR_LEN = 16;

	protected byte[] base;
	protected byte[] mask;
	protected byte[] broadcast;
	protected int maskLength;
	private String cachedString;

	protected Prefix() {
		this.base = null;
		this.mask = null;
		this.broadcast = null;
		this.maskLength = 0;
	}

	public Prefix(InetAddress addr, int maskLength) throws PrefixMaskException {
		Objects.requireNonNull(addr, "addr");
		initPrefix(addr.getAddress(), maskLength);
	}

	public Prefix(byte[] addr, int maskLength) throws PrefixMaskException {
		Objects.requireNonNull(addr, "addr");
		initPrefix(addr, maskLength);
	}

	public static Prefix parseString(String s)
			throws NumberFormatException, UnknownHostException, PrefixMaskException {
		Objects.requireNonNull(s, "s");
		int slash = s.indexOf('/');
		if (slash <= 0 || slash == s.length() - 1 || s.indexOf('/', slash + 1) >= 0) {
			throw new IllegalArgumentException("Invalid prefix specification: " + s);
		}
		InetAddress addr = InetAddress.getByName(s.substring(0, slash));
		int maskLen = Integer.parseInt(s.substring(slash + 1));
		return new Prefix(addr, maskLen);
	}

	protected void setPrefix(byte[] addr, int maskLen) throws PrefixMaskException {
		initPrefix(addr, maskLen);
	}

	protected final void initPrefix(byte[] addr, int maskLen) throws PrefixMaskException {
		Objects.requireNonNull(addr, "addr");
		if (addr.length != INET4_ADDR_LEN && addr.length != INET6_ADDR_LEN) {
			throw new PrefixMaskException(addr, maskLen);
		}
		if (maskLen < 0 || maskLen > addr.length * 8) {
			throw new PrefixMaskException(addr, maskLen);
		}

		this.base = Arrays.copyOf(addr, addr.length);
		this.mask = new byte[addr.length];
		this.broadcast = new byte[addr.length];
		this.maskLength = maskLen;
		this.cachedString = null;

		int fullBytes = maskLen / 8;
		int remBits = maskLen % 8;
		Arrays.fill(this.mask, 0, fullBytes, (byte) 0xff);
		if (remBits > 0) {
			this.mask[fullBytes] = (byte) (0xff << (8 - remBits));
		}

		// 10.0.1.0/24 is legal, 10.0.1.0/23 has non-zero host bits
		for (int i = 0; i < this.mask.length; i++) {
			if (this.base[i] != (byte) (this.base[i] & this.mask[i])) {
				throw new PrefixMaskException(this.base, this.maskLength);
			}
			this.broadcast[i] = (byte) (this.base[i] | ~this.mask[i]);
		}
	}

	public InetAddress getBaseAddress() {
		if (this.base == null) {
			return null;
		}
		try {
			return InetAddress.getByAddress(this.base);
		} catch (UnknownHostException e) {
			return null;
		}
	}

	public InetAddress getBroadcastAddress() {
		if (this.broadcast == null) {
			return null;
		}
		try {
			return InetAddress.getByAddress(this.broadcast);
		} catch (UnknownHostException e) {
			return null;
		}
	}

	public int getMaskLength() {
		return this.maskLength;
	}

	public void setMaskLength(int maskLength) throws PrefixMaskException {
		byte[] temp = Arrays.copyOf(this.base, this.base.length);
		initPrefix(temp, maskLength);
	}

	public boolean matches(InetAddress addr) {
		if (addr == null) {
			return false;
		}
		return matches(addr.getAddress());
	}

	protected boolean matches(byte[] addr) {
		if (addr == null || this.base == null || addr.length != this.base.length) {
			return false;
		}
		for (int i = 0; i < this.base.length; i++) {
			if (this.mask[i] == 0) {
				return true;
			}
			if ((addr[i] & this.mask[i]) != this.base[i]) {
				return false;
			}
		}
		return true;
	}

	public boolean includes(Prefix other) {
		if (other == null) {
			return false;
		}
		return this.matches(other.base) && this.matches(other.broadcast);
	}

	public boolean isIncludedBy(Prefix other) {
		return other != null && other.includes(this);
	}

	@Override
	public String toString() {
		if (cachedString != null) {
			return cachedString;
		}
		if (this.base == null) {
			return "??/" + this.maskLength;
		}
		String formatted;
		if (this.base.length == INET4_ADDR_LEN) {
			formatted = (this.base[0] & 0xff) + "."
					+ (this.base[1] & 0xff) + "."
					+ (this.base[2] & 0xff) + "."
					+ (this.base[3] & 0xff) + "/" + this.maskLength;
		} else {
			try {
				formatted = MRTConstants.ipAddressString(InetAddress.getByAddress(this.base))
						+ "/" + this.maskLength;
			} catch (UnknownHostException e) {
				formatted = "??/" + this.maskLength;
			}
		}
		cachedString = formatted;
		return formatted;
	}

	public boolean isIPv4() {
		return this.base != null && this.base.length == INET4_ADDR_LEN;
	}

	public boolean isIPv6() {
		return this.base != null && this.base.length == INET6_ADDR_LEN;
	}

	@Override
	public int compare(Prefix p1, Prefix p2) {
		Objects.requireNonNull(p1, "p1");
		Objects.requireNonNull(p2, "p2");
		int result = Integer.compare(p1.base.length, p2.base.length);
		if (result == 0) {
			result = Arrays.compareUnsigned(p1.base, p2.base);
			if (result == 0) {
				result = Integer.compare(p1.maskLength, p2.maskLength);
			}
		}
		return result;
	}

	@Override
	public int compareTo(Prefix other) {
		return compare(this, other);
	}

	public boolean equals(Prefix other) {
		if (other == null) {
			return false;
		}
		return this.maskLength == other.maskLength && Arrays.equals(this.base, other.base);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o instanceof Prefix other) {
			return equals(other);
		}
		return false;
	}

	@Override
	public int hashCode() {
		return 31 * Arrays.hashCode(this.base) + this.maskLength;
	}

	public boolean isDefault() {
		if (this.maskLength != 0 || this.base == null) {
			return false;
		}
		for (byte b : this.base) {
			if (b != 0) {
				return false;
			}
		}
		return true;
	}
}
