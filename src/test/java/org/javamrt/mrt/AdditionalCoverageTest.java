package org.javamrt.mrt;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.javamrt.progs.MRT_BinaryToAscii;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AdditionalCoverageTest {

	private static void writeHeader(DataOutputStream out, long time, int type, int subtype, int len)
			throws IOException {
		out.writeInt((int) time);
		out.writeShort(type);
		out.writeShort(subtype);
		out.writeInt(len);
	}

	private static byte[] wrapBgp4mpMessage(long time, int subtype, int afi, long srcAs, long dstAs,
			int bgpType, byte[] bgpPayload) throws IOException {
		ByteArrayOutputStream body = new ByteArrayOutputStream();
		DataOutputStream d = new DataOutputStream(body);
		boolean as4 = (subtype == MRTConstants.BGP4MP_MESSAGE_AS4
				|| subtype == MRTConstants.BGP4MP_MESSAGE_AS4_ADDPATH);
		if (as4) {
			d.writeInt((int) srcAs);
			d.writeInt((int) dstAs);
		} else {
			d.writeShort((int) srcAs);
			d.writeShort((int) dstAs);
		}
		d.writeShort(0);
		d.writeShort(afi);
		int addrSize = (afi == MRTConstants.AFI_IPv4) ? 4 : 16;
		d.write(new byte[addrSize]);
		d.write(new byte[addrSize]);
		for (int i = 0; i < 16; i++) {
			d.writeByte(0xff);
		}
		d.writeShort(19 + bgpPayload.length);
		d.writeByte(bgpType);
		d.write(bgpPayload);
		d.flush();

		ByteArrayOutputStream full = new ByteArrayOutputStream();
		DataOutputStream out = new DataOutputStream(full);
		writeHeader(out, time, MRTConstants.BGP4MP, subtype, body.size());
		out.write(body.toByteArray());
		out.flush();
		return full.toByteArray();
	}

	@Test
	void bgp4mpControlMessagesStateChangeAs4EntryAndAddPath() throws Exception {
		ByteArrayOutputStream stream = new ByteArrayOutputStream();
		DataOutputStream out = new DataOutputStream(stream);

		// OPEN, KEEPALIVE, NOTIFICATION, REFRESH, unknown BGP type
		out.write(wrapBgp4mpMessage(10, MRTConstants.BGP4MP_MESSAGE, MRTConstants.AFI_IPv4, 100, 200,
				MRTConstants.BGP4MSG_OPEN, new byte[]{4, 0, 100, 0, 90, 1, 2, 3, 4, 0}));
		out.write(wrapBgp4mpMessage(11, MRTConstants.BGP4MP_MESSAGE, MRTConstants.AFI_IPv4, 100, 200,
				MRTConstants.BGP4MSG_KEEPALIVE, new byte[0]));
		out.write(wrapBgp4mpMessage(12, MRTConstants.BGP4MP_MESSAGE, MRTConstants.AFI_IPv4, 100, 200,
				MRTConstants.BGP4MSG_NOTIFICATION, new byte[]{6, 0}));
		out.write(wrapBgp4mpMessage(13, MRTConstants.BGP4MP_MESSAGE, MRTConstants.AFI_IPv4, 100, 200,
				MRTConstants.BGP4MSG_REFRESH, new byte[]{0, 1, 0, 1}));

		// BGP4MP_STATE_CHANGE_AS4 (IPv6)
		ByteArrayOutputStream sc4 = new ByteArrayOutputStream();
		DataOutputStream dsc4 = new DataOutputStream(sc4);
		dsc4.writeInt(70000);
		dsc4.writeInt(70001);
		dsc4.writeShort(0);
		dsc4.writeShort(MRTConstants.AFI_IPv6);
		dsc4.write(InetAddress.getByName("2001:db8::1").getAddress());
		dsc4.write(InetAddress.getByName("2001:db8::2").getAddress());
		dsc4.writeShort(1);
		dsc4.writeShort(6);
		dsc4.flush();
		writeHeader(out, 14, MRTConstants.BGP4MP, MRTConstants.BGP4MP_STATE_CHANGE_AS4, sc4.size());
		out.write(sc4.toByteArray());

		// BGP4MP_ENTRY (IPv4)
		ByteArrayOutputStream entry = new ByteArrayOutputStream();
		DataOutputStream de = new DataOutputStream(entry);
		de.writeShort(1); // view
		de.writeShort(0); // status
		de.writeInt(1700000000); // rtime
		de.writeShort(MRTConstants.AFI_IPv4);
		de.writeByte(1); // safi
		de.writeByte(4); // nhl
		de.write(new byte[]{10, 0, 0, 1});
		de.writeByte(24);
		de.write(new byte[]{10, 20, 30});
		de.write(new byte[]{0x40, MRTConstants.AS_PATH, 4, 2, 1, 0, 100});
		de.flush();
		writeHeader(out, 15, MRTConstants.BGP4MP, MRTConstants.BGP4MP_ENTRY, entry.size());
		out.write(entry.toByteArray());

		// BGP4MP_MESSAGE_ADDPATH with MP_REACH (IPv4 + SNPA) & MP_UNREACH (IPv6)
		ByteArrayOutputStream mpReachAttr = new ByteArrayOutputStream();
		// AFI=1, SAFI=1, NHL=4, NH=10.0.0.1, SNPA_NO=1, SNPA_LEN=1, SNPA=0x55, ADD-PATH NLRI(id=5, 192.0.2.0/24)
		byte[] mpReachBody = new byte[]{
				0, 1, 1, 4, 10, 0, 0, 1,
				1, 1, 0x55,
				0, 0, 0, 5, 24, (byte) 192, 0, 2
		};
		mpReachAttr.write(new byte[]{0x40, MRTConstants.MP_REACH, (byte) mpReachBody.length});
		mpReachAttr.write(mpReachBody);

		byte[] mpUnreachBody = new byte[]{
				0, 2, 1,
				0, 0, 0, 9, 32, 0x20, 0x01, 0x0d, (byte) 0xb8
		};
		mpReachAttr.write(new byte[]{0x40, MRTConstants.MP_UNREACH, (byte) mpUnreachBody.length});
		mpReachAttr.write(mpUnreachBody);

		byte[] attrsBytes = mpReachAttr.toByteArray();
		ByteArrayOutputStream updPayload = new ByteArrayOutputStream();
		DataOutputStream du = new DataOutputStream(updPayload);
		du.writeShort(0);
		du.writeShort(attrsBytes.length);
		du.write(attrsBytes);
		du.flush();
		out.write(wrapBgp4mpMessage(16, MRTConstants.BGP4MP_MESSAGE_ADDPATH, MRTConstants.AFI_IPv4, 100, 200,
				MRTConstants.BGP4MSG_UPDATE, updPayload.toByteArray()));

		// Unknown BGP4MP subtype -> generic MRTRecord
		writeHeader(out, 17, MRTConstants.BGP4MP, 99, 2);
		out.writeShort(0);
		out.flush();

		try (BGPFileReader reader = new BGPFileReader(new ByteArrayInputStream(stream.toByteArray()))) {
			assertInstanceOf(Open.class, reader.readNext());
			assertInstanceOf(KeepAlive.class, reader.readNext());
			assertInstanceOf(Notification.class, reader.readNext());
			assertInstanceOf(Refresh.class, reader.readNext());
			assertInstanceOf(StateChange.class, reader.readNext());
			MRTRecord ent = reader.readNext();
			assertInstanceOf(TableDumpv2.class, ent);
			assertEquals(new AS(100), ent.getPeerAS());
			assertInstanceOf(Withdraw.class, reader.readNext());
			MRTRecord adv = reader.readNext();
			assertInstanceOf(Advertisement.class, adv);
			assertEquals("192.0.2.0/24:5", adv.getPrefix().toString());
			assertEquals(99L, reader.readNext().getSubType());
			assertNull(reader.readNext());
		}
	}

	@Test
	void tableDumpV2SubtypesAndUnsupportedSubtypes(@TempDir Path tempDir) throws Exception {
		ByteArrayOutputStream stream = new ByteArrayOutputStream();
		DataOutputStream out = new DataOutputStream(stream);

		// PEER_INDEX_TABLE with 1 IPv6 peer
		ByteArrayOutputStream idx = new ByteArrayOutputStream();
		DataOutputStream di = new DataOutputStream(idx);
		di.writeInt(0x01020304);
		di.writeShort(0);
		di.writeShort(1);
		di.writeByte(0x03); // IPv6 + 4-byte AS
		di.writeInt(0x0a000001);
		di.write(InetAddress.getByName("2001:db8::1").getAddress());
		di.writeInt(65001);
		di.flush();
		writeHeader(out, 20, MRTConstants.TABLE_DUMP_v2, MRTConstants.PEER_INDEX_TABLE, idx.size());
		out.write(idx.toByteArray());

		// RIB_IPV6_UNICAST_ADDPATH (RFC 8050 §4: Path Identifier inside each RIB entry)
		ByteArrayOutputStream rib6 = new ByteArrayOutputStream();
		DataOutputStream dr = new DataOutputStream(rib6);
		dr.writeInt(1); // seq
		dr.writeByte(32); // prefixLen
		dr.write(new byte[]{0x20, 0x01, 0x0d, (byte) 0xb8});
		dr.writeShort(1); // entryCount
		dr.writeShort(0); // peerIndex
		dr.writeInt(20); // origTime
		dr.writeInt(42); // pathId per entry
		dr.writeShort(4); // attrLen
		dr.write(new byte[]{0x40, MRTConstants.ORIGIN, 1, 0});
		dr.flush();
		writeHeader(out, 20, MRTConstants.TABLE_DUMP_v2, MRTConstants.RIB_IPV6_UNICAST_ADDPATH, rib6.size());
		out.write(rib6.toByteArray());

		Path mrtFile = tempDir.resolve("td2.mrt");
		Files.write(mrtFile, stream.toByteArray());

		try (BGPFileReader reader = new BGPFileReader(mrtFile.toFile())) {
			MRTRecord rec = reader.readNext();
			assertInstanceOf(TableDumpv2.class, rec);
			assertTrue(((TableDumpv2) rec).isIPv6());
			assertEquals(42L, rec.getPathId());
			assertTrue(rec.toString().contains("2001:db8::/32:42"));
			assertEquals(0x01020304L, reader.getCollectorBgpId());
		}

		// File:// URL constructor
		try (BGPFileReader urlReader = new BGPFileReader(mrtFile.toUri().toString())) {
			assertNotNull(urlReader.readNext());
		}

		// CLI with -m (StateChange) and missing file
		ByteArrayOutputStream outCli = new ByteArrayOutputStream();
		ByteArrayOutputStream errCli = new ByteArrayOutputStream();
		assertEquals(0, new MRT_BinaryToAscii().run(
				new String[]{"-m", mrtFile.toString(), tempDir.resolve("missing.mrt").toString()},
				new PrintStream(outCli), new PrintStream(errCli)));
		assertTrue(outCli.toString().contains("File not found:"));

		// Unsupported TABLE_DUMP_V2 subtype throws BGPFileReaderException
		ByteArrayOutputStream bad = new ByteArrayOutputStream();
		DataOutputStream db = new DataOutputStream(bad);
		writeHeader(db, 1, MRTConstants.TABLE_DUMP_v2, 99, 2);
		db.writeShort(0);
		db.flush();
		try (BGPFileReader r = new BGPFileReader(new ByteArrayInputStream(bad.toByteArray()))) {
			assertThrows(BGPFileReaderException.class, r::readNext);
		}

		// Unknown TABLE_DUMP subtype
		ByteArrayOutputStream badTd = new ByteArrayOutputStream();
		DataOutputStream dbt = new DataOutputStream(badTd);
		writeHeader(dbt, 1, MRTConstants.TABLE_DUMP, 99, 2);
		dbt.writeShort(0);
		dbt.flush();
		try (BGPFileReader r = new BGPFileReader(new ByteArrayInputStream(badTd.toByteArray()))) {
			assertThrows(BGPFileReaderException.class, r::readNext);
		}
	}

	@Test
	void remainingAttributeEqualsHashCodeAndExceptionBranches(@TempDir Path tempDir) throws Exception {
		// Decode remaining attributes via Attributes
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		baos.write(new byte[]{0x40, MRTConstants.LOCAL_PREF, 4, 0, 0, 0, 100});
		baos.write(new byte[]{0x40, MRTConstants.ORIGINATOR_ID, 4, 10, 0, 0, 1});
		baos.write(new byte[]{0x40, MRTConstants.CLUSTER_LIST, 4, 10, 0, 0, 2});
		baos.write(new byte[]{0x40, MRTConstants.DPA, 6, 0, 10, 0, 0, 0, 1});
		baos.write(new byte[]{0x40, MRTConstants.ADVERTISER, 3, 1, 0, 2});
		baos.write(new byte[]{0x40, MRTConstants.CLUSTER_ID, 2, 0, 3});
		baos.write(new byte[]{0x40, MRTConstants.AGGREGATOR, 6, 0, 10, 10, 0, 0, 1});
		byte[] raw = baos.toByteArray();
		Attributes attrs = new Attributes(raw, raw.length, 0, 2, false);
		assertTrue(attrs.toString().contains("100"));
		assertNotEquals(attrs, "not-attrs");
		assertEquals(attrs, attrs);

		// ExtCommunities unknown type & equality
		ExtCommunities unkExt = new ExtCommunities(new byte[]{0x10, 0x01, 1, 2, 3, 4, 5, 6});
		assertTrue(unkExt.toString().startsWith("0x10:01:"));
		assertEquals(unkExt, new ExtCommunities(new byte[]{0x10, 0x01, 1, 2, 3, 4, 5, 6}));
		assertEquals(unkExt.hashCode(), new ExtCommunities(new byte[]{0x10, 0x01, 1, 2, 3, 4, 5, 6}).hashCode());
		assertNotEquals(unkExt, "x");

		// MpReach empty / AFI > MAX / truncated / equality
		MpReach emptyMp = new MpReach(new byte[]{0, 99, 1, 0}, false);
		assertTrue(emptyMp.getNlri().isEmpty());
		assertTrue(emptyMp.getNextHops().isEmpty());
		assertEquals("", emptyMp.toString());
		assertEquals(99, emptyMp.getAfi());
		assertEquals(1, emptyMp.getSafi());
		assertEquals(emptyMp, new MpReach(new byte[]{0, 99, 1, 0}, false));
		assertEquals(emptyMp.hashCode(), new MpReach(new byte[]{0, 99, 1, 0}, false).hashCode());
		assertThrows(AttributeException.class, () -> new MpReach(new byte[2], false));
		assertThrows(AttributeException.class, () -> new MpReach(new byte[]{0, 1, 1, 10}, false));
		assertThrows(AttributeException.class, () -> new MpReach(new byte[]{0, 1, 1, 3, 1, 2, 3}, false));
		assertThrows(AttributeException.class, () -> new MpUnReach(new byte[2], false));

		MpUnReach mu = new MpUnReach(new byte[]{0, 1, 1, 24, 10, 0, 0}, false);
		assertEquals(1, mu.getAfi());
		assertEquals(1, mu.getSafi());
		assertEquals("10.0.0.0/24 ", mu.toString());
		assertEquals(mu, new MpUnReach(new byte[]{0, 1, 1, 24, 10, 0, 0}, false));
		assertEquals(mu.hashCode(), new MpUnReach(new byte[]{0, 1, 1, 24, 10, 0, 0}, false).hashCode());

		// RFC4893Exception full constructor and setters/getters
		ASPath p = new ASPath();
		p.add(new AS(100));
		RFC4893Exception rfce = new RFC4893Exception(
				MRTConstants.asConfedSet, 50L, InetAddress.getByName("10.0.0.1"), new AS(100), p, p);
		rfce.setOldASPath(p);
		rfce.setAS4Path(p);
		assertEquals(50L, rfce.getTimestamp());
		assertEquals(InetAddress.getByName("10.0.0.1"), rfce.getPeer());
		assertEquals(new AS(100), rfce.getAS());
		assertSame(p, rfce.getOldASPath());
		assertSame(p, rfce.getAS4Path());
		assertTrue(rfce.toString().contains("AS100"));

		// PrefixMaskException impossible address
		PrefixMaskException pme = new PrefixMaskException(new byte[]{1, 2, 3}, 16);
		assertTrue(pme.toString().contains("01.02.03"));
		PrefixMaskException pmeNull = new PrefixMaskException(null, 16);
		assertTrue(pmeNull.toString().contains("null"));

		// BGPFileReaderException constructors
		assertEquals("cause", new BGPFileReaderException("cause").getMessage());
		assertEquals("wrap", new BGPFileReaderException("wrap", new RuntimeException()).getMessage());

		// BGPFileReader propagating RFC4893Exception with peer/time/AS populated
		ByteArrayOutputStream rfcStream = wrapBgp4mpUpdateWithBadAs4();
		try (BGPFileReader r = new BGPFileReader(new ByteArrayInputStream(rfcStream.toByteArray()))) {
			RFC4893Exception thrown = assertThrows(RFC4893Exception.class, r::readNext);
			assertEquals(new AS(65001), thrown.getAS());
			assertEquals(1700000099L, thrown.getTimestamp());
		}

		// MRT_BinaryToAscii handles RFC4893Exception with -v
		Path badFile = tempDir.resolve("bad_rfc4893.mrt");
		Files.write(badFile, rfcStream.toByteArray());
		ByteArrayOutputStream errOut = new ByteArrayOutputStream();
		assertEquals(0, new MRT_BinaryToAscii().run(
				new String[]{"-v", badFile.toString()},
				new PrintStream(new ByteArrayOutputStream()),
				new PrintStream(errOut)));
		assertTrue(errOut.toString().contains("RFC4893 violation"));

		// MRT_BinaryToAscii -o originator filter
		ByteArrayOutputStream origOut = new ByteArrayOutputStream();
		assertEquals(0, new MRT_BinaryToAscii().run(
				new String[]{"-o", "7482", "test/dump_as51861_addpath_disabled_bird_1.5.0_patched.mrt"},
				new PrintStream(origOut),
				new PrintStream(new ByteArrayOutputStream())));
		assertTrue(origOut.toString().contains("2404:0:2000::/36"));

		// TableDump getters & Bgp4Update equals/hashCode
		Prefix p4 = Prefix.parseString("10.0.0.0/8");
		byte[] hdr = new byte[]{0, 0, 0, 1, 0, 16, 0, 1, 0, 0, 0, 0};
		Withdraw w1 = new Withdraw(hdr, InetAddress.getByName("10.0.0.1"), new AS(100), p4);
		Withdraw w2 = new Withdraw(hdr, InetAddress.getByName("10.0.0.1"), new AS(100), p4);
		assertEquals(w1, w2);
		assertEquals(w1.hashCode(), w2.hashCode());
		assertEquals(0, w1.compareTo(w2));
		TableDump td = new TableDump(1, 2, p4, 100L, InetAddress.getByName("10.0.0.1"), new AS(100), attrs);
		assertEquals(1, td.getView());
		assertEquals(2, td.getSequence());
		assertSame(attrs, td.getAttributes());
		assertFalse(td.hasAsPathPrepend());

		// NextHop equals/hashCode/getRaw
		NextHop nh = new NextHop(InetAddress.getByName("10.0.0.1"));
		assertEquals(nh, new NextHop(InetAddress.getByName("10.0.0.1")));
		assertEquals(nh.hashCode(), new NextHop(InetAddress.getByName("10.0.0.1")).hashCode());
		assertEquals(InetAddress.getByName("10.0.0.1"), nh.getRaw());

		// Peer constructor order & non-matching equals
		Peer peer = new Peer(new AS(100), InetAddress.getByName("10.0.0.1"));
		assertEquals(new AS(100), peer.getAs());
		assertEquals(InetAddress.getByName("10.0.0.1"), peer.getIp());
		assertNotEquals(peer, "peer");
		assertNotEquals(List.of(), p4);
	}

	private static ByteArrayOutputStream wrapBgp4mpUpdateWithBadAs4() throws IOException {
		byte[] asPath = new byte[]{0x40, MRTConstants.AS_PATH, 4, 2, 1, 0x5b, (byte) 0xa0};
		byte[] as4Path = new byte[]{(byte) 0xc0, MRTConstants.AS4_PATH, 6, 4, 1, 0, 0, 1, 0}; // confed_seq in AS4_PATH!
		ByteArrayOutputStream payload = new ByteArrayOutputStream();
		DataOutputStream d = new DataOutputStream(payload);
		d.writeShort(0);
		d.writeShort(asPath.length + as4Path.length);
		d.write(asPath);
		d.write(as4Path);
		d.flush();
		byte[] full = wrapBgp4mpMessage(1700000099L, MRTConstants.BGP4MP_MESSAGE, MRTConstants.AFI_IPv4,
				65001, 65002, MRTConstants.BGP4MSG_UPDATE, payload.toByteArray());
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		out.write(full);
		return out;
	}
}
