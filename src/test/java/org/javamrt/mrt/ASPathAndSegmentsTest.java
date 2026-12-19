package org.javamrt.mrt;

import static org.junit.jupiter.api.Assertions.*;

import java.net.InetAddress;
import java.util.List;

import org.junit.jupiter.api.Test;

class ASPathAndSegmentsTest {

	@Test
	void decodesSegmentsAndDetectsPrepending() throws Exception {
		// AS_SEQUENCE(2) len=3 [100, 200, 200], AS_SET(1) len=2 [300, 400]
		byte[] raw = new byte[]{
				MRTConstants.asSequence, 3, 0, 100, 0, (byte) 200, 0, (byte) 200,
				MRTConstants.asSet, 2, 1, 44, 1, (byte) 144
		};
		ASPath path = new ASPath(raw, 2);
		assertEquals(4, path.length());
		assertEquals("100 200 200 (300 400)", path.toString());
		assertTrue(path.hasAsPathPrepend());
		assertEquals(List.of(new AS(200)), path.getPrependers());
		assertFalse(path.hasOriginPrepend());
		assertEquals(1, path.indexOf(new AS(200)));
		assertEquals(2, path.lastIndexOf(new AS(200)));
		assertTrue(path.contains(new AS(100)));
		assertNull(path.get(-1));
		assertNull(path.get(100));

		ASPath canonical = path.canonicalPath();
		assertEquals(3, canonical.length());
		assertFalse(canonical.hasAsPathPrepend());
	}

	@Test
	void compareToComparesSubsequentElementsAfterEqualPrefix() {
		ASPath p1 = new ASPath();
		p1.add(new AS(100));
		p1.add(new AS(200));

		ASPath p2 = new ASPath();
		p2.add(new AS(100));
		p2.add(new AS(300));

		assertTrue(p1.compareTo(p2) < 0);
		assertTrue(p2.compareTo(p1) > 0);
		assertEquals(0, p1.compareTo(p1));
	}

	@Test
	void confedSegmentsAndSetsWorkAndCompareSafely() throws Exception {
		ASSet singleSet = new ASSet(List.of(new AS(65001)));
		assertEquals("(65001)", singleSet.toString());
		assertEquals(1, singleSet.asSetSize());
		assertFalse(singleSet.is4Byte());
		assertTrue(new ASSet(List.of(new AS(70000))).is4Byte());
		assertEquals("()", new ASSet(List.of()).toString());

		ASConfedSequence cs = new ASConfedSequence(List.of(new AS(65100), new AS(65101)));
		assertEquals("[ 65100 65101 ]", cs.toString());
		assertEquals(cs, new ASConfedSequence(List.of(new AS(65100), new AS(65101))));
		assertEquals(cs.hashCode(), new ASConfedSequence(List.of(new AS(65100), new AS(65101))).hashCode());

		ASConfedSet cset = new ASConfedSet(List.of(new AS(65200)));
		assertEquals("{ 65200 }", cset.toString());
		assertEquals(cset, new ASConfedSet(List.of(new AS(65200))));
		assertEquals(cset.hashCode(), new ASConfedSet(List.of(new AS(65200))).hashCode());

		// Decode confed segments via ASPath
		byte[] confedBytes = new byte[]{
				MRTConstants.asConfedSequence, 1, (byte) 0xfe, 0x4c,
				MRTConstants.asConfedSet, 1, (byte) 0xfe, (byte) 0xb0
		};
		ASPath confedPath = new ASPath(confedBytes, 2);
		assertEquals("[ 65100 ] { 65200 }", confedPath.toString());
		assertEquals(new ASConfedSet(List.of(new AS(65200))), confedPath.generator());
		assertTrue(confedPath.isGenerator(new ASConfedSet(List.of(new AS(65200)))));
	}

	@Test
	void malformedSegmentsThrowAttributeException() {
		assertThrows(AttributeException.class, () -> new ASPathSegment(new byte[]{2}, 0, 2));
		assertThrows(AttributeException.class, () -> new ASPathSegment(new byte[]{2, 2, 0, 1}, 0, 2));
		assertThrows(AttributeException.class, () -> new ASPathSegment(new byte[]{2, 0}, 0, 3));
		assertThrows(AttributeException.class, () -> new ASPath(new byte[]{99, 1, 0, 1}, 2));
	}

	@Test
	void rfc4893ReplacesPlaceholdersAndRejectsConfed() throws Exception {
		// AS_PATH: 100 23456 23456
		byte[] as2Bytes = new byte[]{
				MRTConstants.asSequence, 3, 0, 100, 0x5b, (byte) 0xa0, 0x5b, (byte) 0xa0
		};
		ASPath path = new ASPath(as2Bytes, 2);

		// AS4_PATH: 3.335 3.335 (0x0003014f)
		byte[] as4Bytes = new byte[]{
				MRTConstants.asSequence, 2, 0, 3, 1, 79, 0, 3, 1, 79
		};
		RFC4893.replaceAS23456(as4Bytes, path);
		assertEquals("100 3.335 3.335", path.toString());
		assertTrue(path.hasOriginPrepend());

		// Empty AS4_PATH is a no-op; null AS_PATH fails
		RFC4893.replaceAS23456(new byte[0], path);
		assertThrows(AttributeException.class, () -> RFC4893.replaceAS23456(as4Bytes, null));

		// Confed segment inside AS4_PATH throws RFC4893Exception
		byte[] badAs4 = new byte[]{MRTConstants.asConfedSequence, 1, 0, 0, 1, 0};
		RFC4893Exception ex = assertThrows(RFC4893Exception.class,
				() -> RFC4893.replaceAS23456(badAs4, path));
		assertTrue(ex.toString().contains("RFC4893 violation"));
		ex.setTimestamp(12345L);
		ex.setPeer(InetAddress.getByName("192.0.2.1"));
		ex.setAS(new AS(65001));
		assertTrue(ex.getMessage().contains("192.0.2.1"));
	}
}
