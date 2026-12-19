package org.javamrt.mrt;

import static org.junit.jupiter.api.Assertions.*;

import java.net.InetAddress;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class RecordsAndPeerTest {

	private static byte[] header(long time, int type, int subtype, int len) {
		return new byte[]{
				(byte) (time >>> 24), (byte) (time >>> 16), (byte) (time >>> 8), (byte) time,
				(byte) (type >>> 8), (byte) type,
				(byte) (subtype >>> 8), (byte) subtype,
				(byte) (len >>> 24), (byte) (len >>> 16), (byte) (len >>> 8), (byte) len
		};
	}

	@Test
	void peerCompareToEqualsAndHashCode() throws Exception {
		Peer p1 = new Peer(new AS(100), InetAddress.getByName("10.0.0.1"));
		Peer p2 = new Peer(InetAddress.getByName("10.0.0.2"), new AS(100));
		Peer p3 = new Peer(new AS(200), InetAddress.getByName("10.0.0.1"));

		assertTrue(p1.compareTo(p2) < 0);
		assertTrue(p2.compareTo(p1) > 0);
		assertTrue(p1.compareTo(p3) < 0);
		assertEquals(0, p1.compareTo(new Peer(new AS(100), InetAddress.getByName("10.0.0.1"))));
		assertEquals(p1, new Peer(new AS(100), InetAddress.getByName("10.0.0.1")));
		assertEquals(p1.hashCode(), new Peer(new AS(100), InetAddress.getByName("10.0.0.1")).hashCode());
		assertTrue(p1.toString().contains("10.0.0.1"));
	}

	@Test
	void controlAndGenericMrtRecords() throws Exception {
		byte[] hdr = header(1700000000L, MRTConstants.BGP4MP, MRTConstants.BGP4MP_MESSAGE, 10);
		MRTRecord generic = new MRTRecord();
		generic.setGeneric(hdr, new byte[]{1, 2, 3});
		assertEquals(1700000000L, generic.getTime());
		assertEquals(1700000000L, generic.getInstant().getEpochSecond());
		assertEquals(MRTConstants.BGP4MP, generic.getType());
		assertEquals(MRTConstants.BGP4MP_MESSAGE, generic.getSubType());
		assertEquals("MRT|1700000000|16|1", generic.toString());
		assertFalse(generic.hasAsPathPrepend());
		assertNull(generic.getPrefix());
		assertNull(generic.getPeer());
		assertNull(generic.getASPath());
		assertNull(generic.getPeerAS());
		assertNull(generic.toTableDump());
		assertNull(generic.toAdvertisement());
		assertNull(generic.toWithdraw());

		assertEquals("OPEN", new Open(hdr, new byte[0]).toString());
		assertEquals("KEEP_ALIVE", new KeepAlive(hdr, new byte[0]).toString());
		assertEquals("NOTIFICATION", new Notification(hdr, new byte[0]).toString());

		Refresh refresh = new Refresh(hdr, new byte[]{0, 1, 0, 1});
		assertEquals("BGP4MP|1700000000|REFRESH|1|1", refresh.toString());
		assertEquals(1, refresh.getAfi());
		assertEquals(1, refresh.getSafi());
		assertThrows(BGPFileReaderException.class, () -> new Refresh(hdr, new byte[3]));

		StateChange sc = new StateChange(1700000000L, InetAddress.getByName("fec0::1"), new AS(65001), 5, 6);
		assertEquals("BGP4MP|1700000000|STATE|fec0::1|65001|5|6", sc.toString());
		assertEquals(InetAddress.getByName("fec0::1"), sc.getPeer());
		assertEquals(sc.getPeer(), sc.getPeerIP());
		assertEquals(new AS(65001), sc.getPeerAS());
		assertEquals(5, sc.getOldState());
		assertEquals(6, sc.getNewState());

		assertEquals("TODO: genericRIB.toString()", new GenericRib().toString());
	}

	@Test
	void bgp4UpdateAdvertisementWithdrawAndTableDump() throws Exception {
		byte[] hdr = header(1700000000L, MRTConstants.BGP4MP, MRTConstants.BGP4MP_MESSAGE_AS4, 20);
		InetAddress peerIp = InetAddress.getByName("192.0.2.1");
		AS peerAs = new AS(65001);
		Prefix pfx = Prefix.parseString("203.0.113.0/24");
		byte[] attrBytes = new byte[]{
				0x40, MRTConstants.ORIGIN, 1, 0,
				0x40, MRTConstants.AS_PATH, 6, 2, 1, 0, 0, (byte) 0xfd, (byte) 0xe9,
				0x40, MRTConstants.MULTI_EXIT, 4, 0, 0, 0, 42,
				0x40, MRTConstants.COMMUNITY, 4, (byte) 0xfd, (byte) 0xe9, 0, 1
		};
		Attributes attrs = new Attributes(attrBytes, attrBytes.length, 0, 4, false);

		Advertisement adv = new Advertisement(hdr, peerIp, peerAs, pfx, attrs);
		assertSame(adv, adv.toAdvertisement());
		assertNull(adv.toWithdraw());
		assertTrue(adv.isIPv4());
		assertFalse(adv.isIPv6());
		assertEquals("65001:1", adv.getCommunity());
		assertEquals(42L, adv.getMed());
		assertFalse(adv.hasAsPathPrepend());

		Withdraw wd = new Withdraw(hdr, peerIp, peerAs, pfx);
		assertSame(wd, wd.toWithdraw());
		assertNull(wd.toAdvertisement());
		assertTrue(wd.toString().startsWith("BGP4MP|1700000000|W|192.0.2.1|65001|203.0.113.0/24"));
		assertNotEquals(adv, wd);
		assertEquals(0, adv.compare(adv, wd));

		TableDumpv2 td2 = new TableDumpv2(1, 2, pfx, 1700000000L, peerIp, peerAs, attrs);
		assertSame(td2, td2.toTableDump());
		assertSame(td2, td2.toTableDumpv2());
		assertTrue(td2.isIPv4());
		assertFalse(td2.isIPv6());
		assertTrue(td2.matches(InetAddress.getByName("203.0.113.55")));
		assertEquals(1700000000L, td2.getOrigInstant().getEpochSecond());
		assertEquals(1700000000L * 1000L, td2.getOrigTime().getTime());
		assertTrue(td2.toString().startsWith("TABLE_DUMP2|1700000000|B|192.0.2.1|65001|203.0.113.0/24|"));
	}

	@Test
	void indexTableParsesPeersAndValidatesBounds() throws Exception {
		byte[] view = "main".getBytes(StandardCharsets.UTF_8);
		byte[] raw = new byte[]{
				1, 2, 3, 4, // collector BGP id
				0, (byte) view.length, 'm', 'a', 'i', 'n',
				0, 2, // peer count
				0x00, 10, 0, 0, 1, (byte) 192, 0, 2, 1, (byte) 0xfd, (byte) 0xe9, // IPv4, 2-byte AS
				0x03, 10, 0, 0, 2,
				0x20, 0x01, 0x0d, (byte) 0xb8, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1,
				0, 3, 1, 79 // IPv6, 4-byte AS
		};
		IndexTable idx = new IndexTable(raw);
		assertEquals(2, idx.getPeerCount());
		assertArrayEquals(view, idx.getViewName());
		assertEquals(65001L, idx.getPeerAs()[0]);
		assertEquals((3L << 16) | 335L, idx.getPeerAs()[1]);
		assertEquals(InetAddress.getByName("192.0.2.1"), idx.getPeerIp().get(0));
		assertEquals(InetAddress.getByName("2001:db8::1"), idx.getPeerIp().get(1));

		assertThrows(BGPFileReaderException.class, () -> new IndexTable(new byte[4]));
	}
}
