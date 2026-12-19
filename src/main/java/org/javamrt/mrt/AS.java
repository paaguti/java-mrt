// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Objects;

/**
 * Represents a 16-bit or 32-bit BGP Autonomous System Number (ASN).
 *
 * @author paag
 */
public class AS implements Comparable<AS>, Comparator<AS> {
	public static final int AS_TRANS = 23456;
	public static final long MAX_ASN = 0xffffffffL;
	public static final AS NullAS = new AS(0);

	protected byte[] ASCode = {0, 0, 0, 0};

	protected AS() {
	}

	public AS(long asNumber) {
		setASCode(asNumber & 0xffffffffL);
	}

	public AS(byte[] as) throws AttributeException {
		setASCode(as);
	}

	private void setASCode(long val) {
		ASCode[0] = (byte) ((val >>> 24) & 0xff);
		ASCode[1] = (byte) ((val >>> 16) & 0xff);
		ASCode[2] = (byte) ((val >>> 8) & 0xff);
		ASCode[3] = (byte) (val & 0xff);
	}

	private void setASCode(byte[] newval) throws AttributeException {
		Objects.requireNonNull(newval, "as");
		if (newval.length == 2) {
			this.ASCode[0] = 0;
			this.ASCode[1] = 0;
			this.ASCode[2] = newval[0];
			this.ASCode[3] = newval[1];
		} else if (newval.length == 4) {
			System.arraycopy(newval, 0, this.ASCode, 0, 4);
		} else {
			throw new AttributeException("AS must be 2 or 4 bytes long (%d not allowed)", newval.length);
		}
	}

	public long getASN() {
		return ((ASCode[0] & 0xffL) << 24)
				| ((ASCode[1] & 0xffL) << 16)
				| ((ASCode[2] & 0xffL) << 8)
				| (ASCode[3] & 0xffL);
	}

	public void setASN(long asNumber) {
		this.setASCode(asNumber & 0xffffffffL);
	}

	@Override
	public int compareTo(AS other) {
		return compare(this, other);
	}

	@Override
	public int compare(AS as1, AS as2) {
		Objects.requireNonNull(as1, "as1");
		Objects.requireNonNull(as2, "as2");
		return Arrays.compareUnsigned(as1.ASCode, 0, 4, as2.ASCode, 0, 4);
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (other == null || getClass() != other.getClass()) {
			return false;
		}
		AS that = (AS) other;
		return Arrays.equals(this.ASCode, that.ASCode);
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(ASCode);
	}

	/**
	 * @return {@code true} if this is a 4-byte AS number (> 65535)
	 */
	public boolean is4Byte() {
		return this.ASCode[0] != 0 || this.ASCode[1] != 0;
	}

	/**
	 * @return {@code true} if the AS number is 23456 (AS_TRANS, RFC 6793)
	 */
	public boolean isPlaceholder() {
		return getASN() == AS_TRANS;
	}

	@Override
	public String toString() {
		if (this.is4Byte()) {
			return hiWord() + "." + loWord();
		}
		return Integer.toString(loWord());
	}

	private int hiWord() {
		return ((this.ASCode[0] & 0xff) << 8) | (this.ASCode[1] & 0xff);
	}

	private int loWord() {
		return ((this.ASCode[2] & 0xff) << 8) | (this.ASCode[3] & 0xff);
	}

	/**
	 * @param prefix prefix string (e.g., {@code "AS"})
	 * @return a String containing the prefix followed by the AS textual representation
	 */
	public String toString(String prefix) {
		return Objects.requireNonNull(prefix, "prefix").concat(this.toString());
	}

	/**
	 * Parses an AS specification in plain ({@code 65001}, {@code AS65001}, {@code 4200000001})
	 * or asdot ({@code 3.335}, {@code AS3.335}) notation.
	 *
	 * @param asspec AS specification string
	 * @return parsed {@link AS}
	 * @throws IllegalArgumentException if the specification is invalid or out of 32-bit unsigned range
	 */
	public static AS parseString(String asspec) {
		if (asspec == null || asspec.isEmpty()) {
			throw new IllegalArgumentException("Incorrect AS specification: " + asspec);
		}
		String spec = asspec.startsWith("AS") ? asspec.substring(2) : asspec;
		if (spec.isEmpty()) {
			throw new IllegalArgumentException("Incorrect AS specification: " + asspec);
		}

		int dotIdx = spec.indexOf('.');
		if (dotIdx >= 0) {
			if (dotIdx == 0 || dotIdx == spec.length() - 1 || spec.indexOf('.', dotIdx + 1) >= 0) {
				throw new IllegalArgumentException("Incorrect AS specification: " + asspec);
			}
			try {
				long hi = Long.parseLong(spec.substring(0, dotIdx));
				long lo = Long.parseLong(spec.substring(dotIdx + 1));
				if (hi < 0 || hi > 65535 || lo < 0 || lo > 65535) {
					throw new IllegalArgumentException("numbers must be in [0,65535]: " + asspec);
				}
				return new AS((hi << 16) | lo);
			} catch (NumberFormatException e) {
				throw new IllegalArgumentException("Incorrect AS specification: " + asspec, e);
			}
		}

		try {
			long val = Long.parseLong(spec);
			if (val < 0 || val > MAX_ASN) {
				throw new IllegalArgumentException("AS number out of range [0, 4294967295]: " + asspec);
			}
			return new AS(val);
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("Incorrect AS specification: " + asspec, e);
		}
	}
}
