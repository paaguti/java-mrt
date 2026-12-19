package org.javamrt.mrt;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

class ASTest {

	@Test
	void constructorsGettersAndUnsigned32Bit() throws Exception {
		AS as2 = new AS(65001);
		assertEquals(65001L, as2.getASN());
		assertFalse(as2.is4Byte());
		assertFalse(as2.isPlaceholder());
		assertEquals("65001", as2.toString());
		assertEquals("AS65001", as2.toString("AS"));

		AS as4 = new AS((3L << 16) | 335L);
		assertTrue(as4.is4Byte());
		assertEquals("3.335", as4.toString());

		// High-bit set 32-bit ASN (> Integer.MAX_VALUE)
		long highAsn = 0x80000001L;
		AS asHigh = new AS(highAsn);
		assertEquals(highAsn, asHigh.getASN());
		assertTrue(asHigh.is4Byte());
		assertEquals("32768.1", asHigh.toString());

		AS from2Bytes = new AS(new byte[]{0x5b, (byte) 0xa0}); // 23456
		assertEquals(23456L, from2Bytes.getASN());
		assertTrue(from2Bytes.isPlaceholder());
		assertEquals("23456", from2Bytes.toString());

		AS from4Bytes = new AS(new byte[]{0x00, 0x03, 0x01, 0x4f}); // 3.335
		assertEquals(as4, from4Bytes);

		assertThrows(AttributeException.class, () -> new AS(new byte[]{1, 2, 3}));
	}

	@Test
	void equalityHashCodeCompareAndParseString() {
		AS a1 = new AS(65001);
		AS a2 = new AS(65001);
		AS a3 = new AS(4200000001L);

		assertEquals(a1, a2);
		assertEquals(a1.hashCode(), a2.hashCode());
		assertNotEquals(a1, "65001"); // symmetric equals
		assertNotEquals(AS.NullAS, new ASSet(List.of()));
		assertTrue(a1.compareTo(a3) < 0);
		assertTrue(a3.compareTo(a1) > 0);
		assertEquals(0, a1.compare(a1, a2));

		assertEquals(new AS(65001), AS.parseString("65001"));
		assertEquals(new AS(65001), AS.parseString("AS65001"));
		assertEquals(new AS((3L << 16) | 335L), AS.parseString("3.335"));
		assertEquals(new AS((3L << 16) | 335L), AS.parseString("AS3.335"));
		assertEquals(AS.NullAS, AS.parseString("0"));

		assertThrows(IllegalArgumentException.class, () -> AS.parseString(""));
		assertThrows(IllegalArgumentException.class, () -> AS.parseString("AS"));
		assertThrows(IllegalArgumentException.class, () -> AS.parseString("70000.1"));
		assertThrows(IllegalArgumentException.class, () -> AS.parseString("1.70000"));
		assertThrows(IllegalArgumentException.class, () -> AS.parseString("4294967296"));
		assertThrows(IllegalArgumentException.class, () -> AS.parseString("abc"));
	}
}
