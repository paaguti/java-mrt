package org.javamrt.mrt;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProtocolImprovementsTest {

	private static void writeHeader(DataOutputStream out, long time, int type, int subtype, int len)
			throws IOException {
		out.writeInt((int) time);
		out.writeShort(type);
		out.writeShort(subtype);
		out.writeInt(len);
	}

	private static byte[] buildPeerIndex(int peerAs) throws IOException {
		ByteArrayOutputStream idx = new ByteArrayOutputStream();
		DataOutputStream d = new DataOutputStream(idx);
		d.writeInt(0x01020304);
		d.writeShort(0);
		d.writeShort(1);
		d.writeByte(0x02); // IPv4, 4-byte AS
		d.writeInt(0x0a000001);
		d.write(new byte[]{(byte) 192, 0, 2, 10});
		d.writeInt(peerAs);
		d.flush();
		return idx.toByteArray();
	}

	@Test
	void multicastAndGenericRibSubtypesIncludingAddPath() throws Exception {
		ByteArrayOutputStream stream = new ByteArrayOutputStream();
		DataOutputStream out = new DataOutputStream(stream);

		byte[] idxBytes = buildPeerIndex(65001);
		writeHeader(out, 100L, MRTConstants.TABLE_DUMP_v2, MRTConstants.PEER_INDEX_TABLE, idxBytes.length);
		out.write(idxBytes);

		byte[] originAttr = new byte[]{0x40, MRTConstants.ORIGIN, 1, 0};

		// RIB_IPV4_MULTICAST (subtype 3)
		ByteArrayOutputStream m4 = new ByteArrayOutputStream();
		DataOutputStream dm4 = new DataOutputStream(m4);
		dm4.writeInt(1);
		dm4.writeByte(24);
		dm4.write(new byte[]{(byte) 224, 0, 1});
		dm4.writeShort(1);
		dm4.writeShort(0);
		dm4.writeInt(100);
		dm4.writeShort(originAttr.length);
		dm4.write(originAttr);
		dm4.flush();
		writeHeader(out, 100L, MRTConstants.TABLE_DUMP_v2, MRTConstants.RIB_IPV4_MULTICAST, m4.size());
		out.write(m4.toByteArray());

		// RIB_IPV6_MULTICAST_ADDPATH (subtype 11, RFC 8050 §4 per-entry Path Identifier)
		ByteArrayOutputStream m6ap = new ByteArrayOutputStream();
		DataOutputStream dm6 = new DataOutputStream(m6ap);
		dm6.writeInt(2);
		dm6.writeByte(32);
		dm6.write(new byte[]{(byte) 0xff, 0x0e, 0x00, 0x00});
		dm6.writeShort(2); // 2 entries for same prefix with different pathIds!
		dm6.writeShort(0);
		dm6.writeInt(100);
		dm6.writeInt(77); // entry 0 pathId
		dm6.writeShort(originAttr.length);
		dm6.write(originAttr);
		dm6.writeShort(0);
		dm6.writeInt(101);
		dm6.writeInt(88); // entry 1 pathId
		dm6.writeShort(originAttr.length);
		dm6.write(originAttr);
		dm6.flush();
		writeHeader(out, 100L, MRTConstants.TABLE_DUMP_v2, MRTConstants.RIB_IPV6_MULTICAST_ADDPATH, m6ap.size());
		out.write(m6ap.toByteArray());

		// RIB_GENERIC_AP (subtype 12, RFC 8050 §4 per-entry Path Identifier)
		ByteArrayOutputStream gen = new ByteArrayOutputStream();
		DataOutputStream dg = new DataOutputStream(gen);
		dg.writeInt(3);
		dg.writeShort(MRTConstants.AFI_IPv4);
		dg.writeByte(MRTConstants.SAFI_UNICAST_MULTICAST);
		dg.writeByte(16);
		dg.write(new byte[]{10, 20});
		dg.writeShort(1);
		dg.writeShort(0);
		dg.writeInt(100);
		dg.writeInt(99); // pathId
		dg.writeShort(originAttr.length);
		dg.write(originAttr);
		dg.flush();
		writeHeader(out, 100L, MRTConstants.TABLE_DUMP_v2, MRTConstants.RIB_GENERIC_AP, gen.size());
		out.write(gen.toByteArray());

		try (BGPFileReader reader = new BGPFileReader(new ByteArrayInputStream(stream.toByteArray()))) {
			List<MRTRecord> records = reader.stream().toList();
			assertEquals(4, records.size());

			TableDumpv2 r1 = (TableDumpv2) records.get(0);
			assertTrue(r1.isMulticast());
			assertEquals(MRTConstants.SAFI_MULTICAST, r1.getSafi());
			assertEquals("224.0.1.0/24", r1.getPrefix().toString());
			assertFalse(r1.hasPathId());

			TableDumpv2 r2 = (TableDumpv2) records.get(1);
			assertTrue(r2.isMulticast());
			assertTrue(r2.hasPathId());
			assertEquals(77L, r2.getPathId());
			assertTrue(r2.toString().contains("|ff0e::/32:77|"));

			TableDumpv2 r3 = (TableDumpv2) records.get(2);
			assertEquals(88L, r3.getPathId());
			assertTrue(r3.toString().contains("|ff0e::/32:88|"));

			GenericRib r4 = (GenericRib) records.get(3);
			assertEquals(MRTConstants.AFI_IPv4, r4.getAfi());
			assertEquals(MRTConstants.SAFI_UNICAST_MULTICAST, r4.getSafi());
			assertEquals(99L, r4.getPathId());
			assertTrue(r4.toString().contains("|10.20.0.0/16:99|"));
		}
	}

	@Test
	void bgp4mpEtAndLocalSubtypesAndLargeCommunities() throws Exception {
		ByteArrayOutputStream stream = new ByteArrayOutputStream();
		DataOutputStream out = new DataOutputStream(stream);

		// Large Community attribute (type 32): 65001:100:200 4200000001:1:2
		byte[] largeCommData = new byte[]{
				0, 0, (byte) 0xfd, (byte) 0xe9, 0, 0, 0, 100, 0, 0, 0, (byte) 200,
				(byte) 0xfa, 0x56, (byte) 0xea, 0x01, 0, 0, 0, 1, 0, 0, 0, 2
		};

		ByteArrayOutputStream attrs = new ByteArrayOutputStream();
		attrs.write(new byte[]{0x40, MRTConstants.ORIGIN, 1, 0});
		attrs.write(new byte[]{0x40, MRTConstants.AS_PATH, 6, 2, 1, 0, 0, (byte) 0xfd, (byte) 0xe9});
		attrs.write(new byte[]{(byte) 0xc0, MRTConstants.LARGE_COMMUNITY, (byte) largeCommData.length});
		attrs.write(largeCommData);
		byte[] attrBytes = attrs.toByteArray();

		// BGP4MP_ET (type 17) with BGP4MP_MESSAGE_LOCAL_AS4_ADDPATH (subtype 11)
		ByteArrayOutputStream body = new ByteArrayOutputStream();
		DataOutputStream d = new DataOutputStream(body);
		d.writeInt(543210); // microseconds
		d.writeInt(65001);
		d.writeInt(65002);
		d.writeShort(0);
		d.writeShort(MRTConstants.AFI_IPv4);
		d.write(InetAddress.getByName("192.0.2.1").getAddress());
		d.write(InetAddress.getByName("192.0.2.2").getAddress());
		for (int i = 0; i < 16; i++) {
			d.writeByte(0xff);
		}
		ByteArrayOutputStream payload = new ByteArrayOutputStream();
		DataOutputStream dp = new DataOutputStream(payload);
		dp.writeShort(0); // unfeasibleLen
		dp.writeShort(attrBytes.length);
		dp.write(attrBytes);
		dp.writeInt(123); // pathId
		dp.writeByte(24);
		dp.write(new byte[]{(byte) 198, 51, 100});
		dp.flush();

		d.writeShort(19 + payload.size());
		d.writeByte(MRTConstants.BGP4MSG_UPDATE);
		d.write(payload.toByteArray());
		d.flush();

		writeHeader(out, 1700000500L, MRTConstants.BGP4MP_ET, MRTConstants.BGP4MP_MESSAGE_LOCAL_AS4_ADDPATH, body.size());
		out.write(body.toByteArray());

		try (BGPFileReader reader = new BGPFileReader(new ByteArrayInputStream(stream.toByteArray()))) {
			MRTRecord rec = reader.readNext();
			Advertisement adv = assertInstanceOf(Advertisement.class, rec);
			assertEquals(1700000500L, adv.getTime());
			assertEquals(543210L, adv.getMicroseconds());
			assertEquals(543210_000, adv.getInstant().getNano());
			assertTrue(adv.hasPathId());
			assertEquals(123L, adv.getPathId());
			assertEquals("65001:100:200 4200000001:1:2", adv.getAttributes().getLargeCommunity().toString());
			assertEquals(2, adv.getAttributes().getLargeCommunity().size());
		}

		assertEquals("", LargeCommunity.empty().toString());
		assertEquals(0, LargeCommunity.empty().size());
		assertThrows(AttributeException.class, () -> new LargeCommunity(new byte[5]));
	}

	@Test
	void ssrfDefaultBlockMaxCountLimitsAndIterableStreamErrors(@TempDir Path tempDir) throws Exception {
		// Remote http/https disabled by default in BGPFileReader(String)
		assertThrows(IOException.class, () -> new BGPFileReader("https://example.com/dump.mrt"));
		assertThrows(IOException.class, () -> new BGPFileReader("http://example.com/dump.mrt"));

		// BGPFileReader.open(URI) works for file:// URIs
		Path sample = tempDir.resolve("empty.mrt");
		Files.write(sample, new byte[0]);
		try (BGPFileReader reader = BGPFileReader.open(URI.create(sample.toUri().toString()))) {
			assertFalse(reader.iterator().hasNext());
		}

		// maxPeerCount enforcement
		ByteArrayOutputStream peerStream = new ByteArrayOutputStream();
		DataOutputStream dp = new DataOutputStream(peerStream);
		byte[] idxBytes = buildPeerIndex(65001);
		writeHeader(dp, 1, MRTConstants.TABLE_DUMP_v2, MRTConstants.PEER_INDEX_TABLE, idxBytes.length);
		dp.write(idxBytes);
		dp.flush();
		try (BGPFileReader r = new BGPFileReader(new ByteArrayInputStream(peerStream.toByteArray()))) {
			r.setMaxPeerCount(0 + 1);
			assertEquals(1, r.getMaxPeerCount());
			r.setMaxEntryCount(10);
			assertEquals(10, r.getMaxEntryCount());
		}
		try (BGPFileReader r = new BGPFileReader(new ByteArrayInputStream(
				new byte[]{0, 0, 0, 1, 0, 13, 0, 1, 0, 0, 0, 8, 1, 2, 3, 4, 0, 0, 0, 5}))) {
			r.setMaxPeerCount(2);
			assertThrows(BGPFileReaderException.class, r::readNext);
		}

		// stream() wraps parse errors in MRTStreamException
		try (BGPFileReader badStream = new BGPFileReader(new ByteArrayInputStream(new byte[]{1, 2, 3}))) {
			assertThrows(MRTStreamException.class, () -> badStream.stream().toList());
		}
	}
}
