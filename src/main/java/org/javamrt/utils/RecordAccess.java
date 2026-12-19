// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.utils;

import java.io.PrintStream;
import java.util.Arrays;
import java.util.Objects;

/**
 * Big-endian unsigned integer and byte-slice reading utilities with strict bounds checking.
 */
public final class RecordAccess {

	private static final char[] HEX_DIGITS = "0123456789ABCDEF".toCharArray();

	private RecordAccess() {
	}

	public static long getU32(byte[] buffer, int offset) {
		Objects.requireNonNull(buffer, "buffer");
		Objects.checkFromIndexSize(offset, 4, buffer.length);
		return ((buffer[offset] & 0xffL) << 24)
				| ((buffer[offset + 1] & 0xffL) << 16)
				| ((buffer[offset + 2] & 0xffL) << 8)
				| (buffer[offset + 3] & 0xffL);
	}

	public static long getUINT(byte[] buffer, int offset, int size) {
		Objects.requireNonNull(buffer, "buffer");
		if (size < 0 || size > 8) {
			throw new IllegalArgumentException("size must be between 0 and 8, got " + size);
		}
		Objects.checkFromIndexSize(offset, size, buffer.length);
		long result = 0;
		for (int i = 0; i < size; i++) {
			result = (result << 8) | (buffer[offset + i] & 0xffL);
		}
		return result;
	}

	public static int getU16(byte[] buffer, int offset) {
		Objects.requireNonNull(buffer, "buffer");
		Objects.checkFromIndexSize(offset, 2, buffer.length);
		return ((buffer[offset] & 0xff) << 8) | (buffer[offset + 1] & 0xff);
	}

	public static int getU8(byte[] buffer, int offset) {
		Objects.requireNonNull(buffer, "buffer");
		Objects.checkIndex(offset, buffer.length);
		return buffer[offset] & 0xff;
	}

	public static byte[] getBytes(byte[] buffer, int offset, int length) {
		Objects.requireNonNull(buffer, "buffer");
		Objects.checkFromIndexSize(offset, length, buffer.length);
		return Arrays.copyOfRange(buffer, offset, offset + length);
	}

	public static String arrayToString(byte[] buffer) {
		Objects.requireNonNull(buffer, "buffer");
		return arrayToString(buffer, 0, buffer.length);
	}

	public static String arrayToString(byte[] buffer, int offset, int len) {
		Objects.requireNonNull(buffer, "buffer");
		Objects.checkFromIndexSize(offset, len, buffer.length);
		StringBuilder result = new StringBuilder(len * 4 + 16);

		int start = offset - (offset % 8);
		int end = offset + len;
		for (int i = start; i < end; i++) {
			if (i % 8 == 0) {
				result.append(String.format("%n%4d\t", i));
			}
			if (i >= offset) {
				int b = buffer[i] & 0xff;
				result.append(HEX_DIGITS[b >>> 4]).append(HEX_DIGITS[b & 0x0f]).append(' ');
			} else {
				result.append("   ");
			}
		}
		result.append('\n');
		return result.toString();
	}

	public static void dump(PrintStream out, byte[] buffer, int offset, int len) {
		out.print(arrayToString(buffer, offset, len));
	}

	public static void dump(byte[] buffer, int offset, int len) {
		dump(System.out, buffer, offset, len);
	}

	public static void dump(PrintStream out, byte[] buffer, int len) {
		out.print(arrayToString(buffer, 0, len));
	}

	public static void dump(byte[] buffer, int len) {
		dump(System.out, buffer, len);
	}

	public static void dump(PrintStream out, byte[] buffer) {
		out.printf("buffer is %d bytes long", buffer.length);
		out.print(arrayToString(buffer, 0, buffer.length));
	}

	public static void dump(byte[] buffer) {
		dump(System.out, buffer);
	}
}
