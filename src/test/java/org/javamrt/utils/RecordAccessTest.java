package org.javamrt.utils;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import org.junit.jupiter.api.Test;

class RecordAccessTest {

	@Test
	void unsignedIntegerReadsAndHighBitValues() {
		byte[] buf = new byte[]{
				(byte) 0xff, (byte) 0x80, 0x00, 0x01,
				0x12, 0x34, 0x56, 0x78
		};
		assertEquals(0xff, RecordAccess.getU8(buf, 0));
		assertEquals(0xff80, RecordAccess.getU16(buf, 0));
		assertEquals(0xff800001L, RecordAccess.getU32(buf, 0));
		assertEquals(0xff80000112345678L, RecordAccess.getUINT(buf, 0, 8));
		assertEquals(0x12345678L, RecordAccess.getUINT(buf, 4, 4));
		assertEquals(0L, RecordAccess.getUINT(buf, 0, 0));
		assertArrayEquals(new byte[]{(byte) 0x80, 0x00}, RecordAccess.getBytes(buf, 1, 2));
	}

	@Test
	void boundsAndArgumentValidation() {
		byte[] buf = new byte[]{1, 2, 3};
		assertThrows(IndexOutOfBoundsException.class, () -> RecordAccess.getU8(buf, 3));
		assertThrows(IndexOutOfBoundsException.class, () -> RecordAccess.getU16(buf, 2));
		assertThrows(IndexOutOfBoundsException.class, () -> RecordAccess.getU32(buf, 0));
		assertThrows(IndexOutOfBoundsException.class, () -> RecordAccess.getBytes(buf, 1, 3));
		assertThrows(IllegalArgumentException.class, () -> RecordAccess.getUINT(buf, 0, 9));
		assertThrows(IllegalArgumentException.class, () -> RecordAccess.getUINT(buf, 0, -1));
	}

	@Test
	void hexFormattingAndDump() {
		byte[] buf = new byte[]{0x0a, (byte) 0xff, 0x00, 0x10, 0x20, 0x30, 0x40, 0x50, 0x60};
		String full = RecordAccess.arrayToString(buf);
		assertTrue(full.contains("0A FF 00 10 20 30 40 50"));
		assertTrue(full.contains("60"));

		String slice = RecordAccess.arrayToString(buf, 2, 3);
		assertTrue(slice.contains("      00 10 20"));

		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		PrintStream ps = new PrintStream(baos);
		RecordAccess.dump(ps, buf);
		RecordAccess.dump(ps, buf, 4);
		RecordAccess.dump(ps, buf, 1, 2);
		assertTrue(baos.toString().contains("buffer is 9 bytes long"));
	}

	@Test
	void inetAddressComparatorAndDebugHelpers() throws Exception {
		InetAddressComparator cmp = new InetAddressComparator();
		var v4a = java.net.InetAddress.getByName("10.0.0.1");
		var v4b = java.net.InetAddress.getByName("192.168.1.1");
		var v6 = java.net.InetAddress.getByName("2001:db8::1");
		assertTrue(cmp.compare(v4a, v4b) < 0);
		assertTrue(cmp.compare(v4b, v4a) > 0);
		assertEquals(0, cmp.compare(v4a, java.net.InetAddress.getByName("10.0.0.1")));
		assertTrue(cmp.compare(v4b, v6) < 0);
		assertTrue(cmp.compare(v6, v4a) > 0);

		ByteArrayOutputStream dbgOut = new ByteArrayOutputStream();
		PrintStream orig = Debug.debugStream;
		try {
			Debug.setDebugStream(new PrintStream(dbgOut));
			Debug.setDebug(false);
			Debug.println("hidden");
			assertEquals("", dbgOut.toString());
			Debug.setDebug(true);
			Debug.print("a");
			Debug.println("b");
			Debug.printf("%d", 42);
			Debug.dump(new byte[]{0x01, 0x02});
			String s = dbgOut.toString();
			assertTrue(s.contains("ab"));
			assertTrue(s.contains("42"));
			assertTrue(s.contains("01 02"));
		} finally {
			Debug.setDebug(false);
			Debug.setDebugStream(orig);
		}
	}
}
