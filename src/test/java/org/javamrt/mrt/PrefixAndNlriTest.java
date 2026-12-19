package org.javamrt.mrt;

import static org.junit.jupiter.api.Assertions.*;

import java.net.InetAddress;

import org.junit.jupiter.api.Test;

class PrefixAndNlriTest {

	@Test
	void prefixParsingMatchingIncludesAndEquality() throws Exception {
		Prefix p24 = Prefix.parseString("192.0.2.0/24");
		Prefix p25 = Prefix.parseString("192.0.2.128/25");
		assertTrue(p24.isIPv4());
		assertFalse(p24.isIPv6());
		assertTrue(p24.includes(p25));
		assertTrue(p25.isIncludedBy(p24));
		assertTrue(p24.matches(InetAddress.getByName("192.0.2.42")));
		assertFalse(p24.matches(InetAddress.getByName("192.0.3.1")));
		assertEquals("192.0.2.0", p24.getBaseAddress().getHostAddress());
		assertEquals("192.0.2.255", p24.getBroadcastAddress().getHostAddress());
		assertEquals("192.0.2.0/24", p24.toString());

		Prefix p24Copy = Prefix.parseString("192.0.2.0/24");
		assertEquals(p24, p24Copy);
		assertEquals(p24.hashCode(), p24Copy.hashCode());
		assertTrue(p24.compareTo(p25) < 0);

		Prefix defV4 = Prefix.parseString("0.0.0.0/0");
		assertTrue(defV4.isDefault());
		assertFalse(p24.isDefault());

		Prefix p6 = Prefix.parseString("2001:db8::/32");
		assertTrue(p6.isIPv6());
		assertEquals("2001:db8::/32", p6.toString());
		assertTrue(p24.compareTo(p6) < 0);

		p24.setMaskLength(24);
		assertEquals(24, p24.getMaskLength());
	}

	@Test
	void invalidPrefixesAndMasksThrowPrefixMaskException() {
		assertThrows(PrefixMaskException.class, () -> new Prefix(new byte[]{10, 0, 1, 0}, 23));
		assertThrows(PrefixMaskException.class, () -> new Prefix(new byte[]{10, 0, 0, 0}, -1));
		assertThrows(PrefixMaskException.class, () -> new Prefix(new byte[]{10, 0, 0, 0}, 33));
		assertThrows(PrefixMaskException.class, () -> new Prefix(new byte[]{1, 2, 3}, 16));
		assertThrows(IllegalArgumentException.class, () -> Prefix.parseString("192.0.2.0"));
	}

	@Test
	void nlriWithAndWithoutAddPathAndBoundsChecks() throws Exception {
		// IPv4 /24 without ADD-PATH: mask=24, 192.0.2
		byte[] v4 = new byte[]{24, (byte) 192, 0, 2};
		Nlri n1 = new Nlri(v4, 0, MRTConstants.AFI_IPv4, false);
		assertEquals("192.0.2.0/24", n1.toString());
		assertEquals(4, n1.getOffset());
		assertEquals(-1L, n1.getPathId());

		// IPv4 /24 with ADD-PATH: pathId=42
		byte[] v4ap = new byte[]{0, 0, 0, 42, 24, (byte) 192, 0, 2};
		Nlri n2 = new Nlri(v4ap, 0, MRTConstants.AFI_IPv4, true);
		assertEquals("192.0.2.0/24:42", n2.toString());
		assertEquals(8, n2.getOffset());
		assertEquals(42L, n2.getPathId());
		assertTrue(n2.hasPathId());
		// Prefix/Nlri equality is symmetric on the CIDR prefix itself
		assertEquals(n1, n2);
		assertEquals(n2, n1);
		assertNotEquals(n1.getPathId(), n2.getPathId());

		// Malformed NLRI: maskLen=255 for IPv4 must throw BGPFileReaderException (not AIOOBE!)
		assertThrows(BGPFileReaderException.class,
				() -> new Nlri(new byte[]{(byte) 255, 0, 0, 0}, 0, MRTConstants.AFI_IPv4, false));
		// Truncated prefix bytes
		assertThrows(BGPFileReaderException.class,
				() -> new Nlri(new byte[]{24, (byte) 192, 0}, 0, MRTConstants.AFI_IPv4, false));
		// Unknown AFI
		assertThrows(BGPFileReaderException.class,
				() -> new Nlri(new byte[]{8, 10}, 0, 99, false));
	}
}
