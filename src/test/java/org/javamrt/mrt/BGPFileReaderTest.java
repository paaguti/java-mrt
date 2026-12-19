package org.javamrt.mrt;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPOutputStream;

import org.javamrt.progs.MRT_BinaryToAscii;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BGPFileReaderTest {

	private static void writeHeader(DataOutputStream out, long time, int type, int subtype, int len)
			throws IOException {
		out.writeInt((int) time);
		out.writeShort(type);
		out.writeShort(subtype);
		out.writeInt(len);
	}

	private static byte[] buildBgp4mpUpdateRecord(long time, int subtype, long srcAs, long dstAs,
			byte[] bgpPayload) throws IOException {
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
		d.writeShort(0); // iface
		d.writeShort(MRTConstants.AFI_IPv4);
		d.write(new byte[]{(byte) 192, 0, 2, 1});
		d.write(new byte[]{(byte) 192, 0, 2, 2});
		// 16-byte BGP marker
		for (int i = 0; i < 16; i++) {
			d.writeByte(0xff);
		}
		int bgpLen = 19 + bgpPayload.length;
		d.writeShort(bgpLen);
		d.writeByte(MRTConstants.BGP4MSG_UPDATE);
		d.write(bgpPayload);
		d.flush();

		byte[] bodyBytes = body.toByteArray();
		ByteArrayOutputStream full = new ByteArrayOutputStream();
		DataOutputStream out = new DataOutputStream(full);
		writeHeader(out, time, MRTConstants.BGP4MP, subtype, bodyBytes.length);
		out.write(bodyBytes);
		out.flush();
		return full.toByteArray();
	}

	@Test
	void parsesAllMrtRecordTypesAndDripFedStreams(@TempDir Path tempDir) throws Exception {
		ByteArrayOutputStream streamBytes = new ByteArrayOutputStream();
		DataOutputStream out = new DataOutputStream(streamBytes);

		// 1. TABLE_DUMP IPv4 (type 12)
		ByteArrayOutputStream tdBody = new ByteArrayOutputStream();
		DataOutputStream td = new DataOutputStream(tdBody);
		td.writeShort(0); // view
		td.writeShort(1); // seq
		td.write(new byte[]{10, 0, 0, 0}); // prefix
		td.writeByte(8); // mask
		td.writeByte(1); // status
		td.writeInt(1700000001); // orig time
		td.write(new byte[]{(byte) 192, 0, 2, 1}); // peer ip
		td.writeShort(65001); // peer as
		byte[] tdAttrs = new byte[]{0x40, MRTConstants.ORIGIN, 1, 0};
		td.writeShort(tdAttrs.length);
		td.write(tdAttrs);
		td.flush();
		writeHeader(out, 1700000001L, MRTConstants.TABLE_DUMP, MRTConstants.AFI_IPv4, tdBody.size());
		out.write(tdBody.toByteArray());

		// 2. TABLE_DUMP_V2 PEER_INDEX_TABLE + RIB_IPV4_UNICAST
		ByteArrayOutputStream idxBody = new ByteArrayOutputStream();
		DataOutputStream idx = new DataOutputStream(idxBody);
		idx.writeInt(0x01020304); // collector id
		byte[] viewName = "v1".getBytes(StandardCharsets.UTF_8);
		idx.writeShort(viewName.length);
		idx.write(viewName);
		idx.writeShort(1); // 1 peer
		idx.writeByte(0x02); // IPv4, 4-byte AS
		idx.writeInt(0x0a000001);
		idx.write(new byte[]{(byte) 192, 0, 2, 10});
		idx.writeInt((int) 4200000001L);
		idx.flush();
		writeHeader(out, 1700000002L, MRTConstants.TABLE_DUMP_v2, MRTConstants.PEER_INDEX_TABLE, idxBody.size());
		out.write(idxBody.toByteArray());

		ByteArrayOutputStream ribBody = new ByteArrayOutputStream();
		DataOutputStream rib = new DataOutputStream(ribBody);
		rib.writeInt(7); // seq
		rib.writeByte(24);
		rib.write(new byte[]{(byte) 203, 0, 113}); // 203.0.113.0/24
		rib.writeShort(1); // entry count
		rib.writeShort(0); // peerIndex 0
		rib.writeInt(1700000002); // origTime
		rib.writeShort(tdAttrs.length);
		rib.write(tdAttrs);
		rib.flush();
		writeHeader(out, 1700000002L, MRTConstants.TABLE_DUMP_v2, MRTConstants.RIB_IPV4_UNICAST, ribBody.size());
		out.write(ribBody.toByteArray());

		// 3. BGP4MP_STATE_CHANGE & BGP4MP_STATE_CHANGE_AS4
		ByteArrayOutputStream scBody = new ByteArrayOutputStream();
		DataOutputStream sc = new DataOutputStream(scBody);
		sc.writeShort(65001);
		sc.writeShort(65002);
		sc.writeShort(0);
		sc.writeShort(MRTConstants.AFI_IPv4);
		sc.write(new byte[]{(byte) 192, 0, 2, 1, (byte) 192, 0, 2, 2});
		sc.writeShort(5);
		sc.writeShort(6);
		sc.flush();
		writeHeader(out, 1700000003L, MRTConstants.BGP4MP, MRTConstants.BGP4MP_STATE_CHANGE, scBody.size());
		out.write(scBody.toByteArray());

		// 4. BGP4MP_MESSAGE_AS4 UPDATE with withdrawal + advertisement
		ByteArrayOutputStream bgpPayload = new ByteArrayOutputStream();
		DataOutputStream bp = new DataOutputStream(bgpPayload);
		bp.writeShort(3); // unfeasibleLen
		bp.writeByte(16);
		bp.write(new byte[]{10, 1}); // withdraw 10.1.0.0/16
		byte[] updAttrs = new byte[]{
				0x40, MRTConstants.ORIGIN, 1, 0,
				0x40, MRTConstants.AS_PATH, 6, 2, 1, 0, 0, (byte) 0xfd, (byte) 0xe9
		};
		bp.writeShort(updAttrs.length);
		bp.write(updAttrs);
		bp.writeByte(24);
		bp.write(new byte[]{(byte) 198, 51, 100}); // advertise 198.51.100.0/24
		bp.flush();
		out.write(buildBgp4mpUpdateRecord(1700000004L, MRTConstants.BGP4MP_MESSAGE_AS4,
				65001, 65002, bgpPayload.toByteArray()));

		// 5. Unknown MRT record type
		writeHeader(out, 1700000005L, 99, 1, 2);
		out.writeShort(0x1234);
		out.flush();

		byte[] mrtData = streamBytes.toByteArray();

		// Drip-feed 1 byte per read() to verify partial-read handling!
		InputStream oneByteStream = new FilterInputStream(new ByteArrayInputStream(mrtData)) {
			@Override
			public int read(byte[] b, int off, int len) throws IOException {
				int val = in.read();
				if (val == -1) {
					return -1;
				}
				b[off] = (byte) val;
				return 1;
			}
		};

		try (BGPFileReader reader = new BGPFileReader(oneByteStream)) {
			MRTRecord r1 = reader.readNext();
			assertInstanceOf(TableDump.class, r1);
			assertEquals("10.0.0.0/8", r1.getPrefix().toString());

			MRTRecord r2 = reader.readNext();
			assertInstanceOf(TableDumpv2.class, r2);
			assertEquals("203.0.113.0/24", r2.getPrefix().toString());
			assertEquals("v1", reader.getViewName());
			assertEquals(1, reader.getPeerCount());

			MRTRecord r3 = reader.readNext();
			assertInstanceOf(StateChange.class, r3);

			MRTRecord r4 = reader.readNext();
			assertInstanceOf(Withdraw.class, r4);
			assertEquals("10.1.0.0/16", r4.getPrefix().toString());

			MRTRecord r5 = reader.readNext();
			assertInstanceOf(Advertisement.class, r5);
			assertEquals("198.51.100.0/24", r5.getPrefix().toString());

			MRTRecord r6 = reader.readNext();
			assertEquals(99, r6.getType());

			assertNull(reader.readNext());
			assertTrue(reader.eof());
			assertEquals(6L, reader.mrtRecords());
		}

		// Also verify GZIP reading via Path and File constructors
		Path gzPath = tempDir.resolve("sample.mrt.gz");
		try (var gz = new GZIPOutputStream(Files.newOutputStream(gzPath))) {
			gz.write(mrtData);
		}
		try (BGPFileReader gzReader = new BGPFileReader(gzPath)) {
			assertNotNull(gzReader.readNext());
		}
		try (BGPFileReader strReader = new BGPFileReader(gzPath.toString())) {
			assertNotNull(strReader.readNext());
		}
	}

	@Test
	void securityAndBoundsRejectMalformedAndOversizedRecords() throws Exception {
		// Oversized / high-bit record length (0x80000000) must throw BGPFileReaderException, not NegativeArraySizeException/OOM
		byte[] evilLen = new byte[]{
				0, 0, 0, 1,
				0, MRTConstants.BGP4MP,
				0, MRTConstants.BGP4MP_MESSAGE,
				(byte) 0x80, 0x00, 0x00, 0x00
		};
		try (BGPFileReader reader = new BGPFileReader(new ByteArrayInputStream(evilLen))) {
			assertThrows(BGPFileReaderException.class, reader::readNext);
		}

		// Custom small maxRecordLength
		byte[] medLen = new byte[]{
				0, 0, 0, 1,
				0, MRTConstants.BGP4MP,
				0, MRTConstants.BGP4MP_MESSAGE,
				0, 0, 0, 100
		};
		try (BGPFileReader reader = new BGPFileReader(new ByteArrayInputStream(medLen))) {
			reader.setMaxRecordLength(50);
			assertEquals(50, reader.getMaxRecordLength());
			assertThrows(BGPFileReaderException.class, reader::readNext);
		}

		// Truncated header & truncated body
		try (BGPFileReader reader = new BGPFileReader(new ByteArrayInputStream(new byte[]{1, 2, 3}))) {
			assertThrows(BGPFileReaderException.class, reader::readNext);
		}
		try (BGPFileReader reader = new BGPFileReader(new ByteArrayInputStream(medLen))) {
			assertThrows(BGPFileReaderException.class, reader::readNext);
		}

		// Disallowed URL scheme
		assertThrows(IOException.class, () -> new BGPFileReader("ftp://example.com/dump.mrt"));

		// Calling readNext after close() throws IOException
		BGPFileReader closedReader = new BGPFileReader(new ByteArrayInputStream(new byte[0]));
		closedReader.close();
		assertThrows(IOException.class, closedReader::readNext);

		// TABLE_DUMP_V2 RIB without PEER_INDEX_TABLE
		ByteArrayOutputStream noPeerIdx = new ByteArrayOutputStream();
		DataOutputStream d = new DataOutputStream(noPeerIdx);
		writeHeader(d, 1, MRTConstants.TABLE_DUMP_v2, MRTConstants.RIB_IPV4_UNICAST, 8);
		d.writeLong(0);
		d.flush();
		try (BGPFileReader reader = new BGPFileReader(new ByteArrayInputStream(noPeerIdx.toByteArray()))) {
			assertThrows(BGPFileReaderException.class, reader::readNext);
		}
	}

	@Test
	void goldenBirdMrtFixturesAndCliFilteringMatchExpectedOutput() throws Exception {
		Path disabledMrt = Path.of("test/dump_as51861_addpath_disabled_bird_1.5.0_patched.mrt");
		Path disabledTxt = Path.of("test/dump_as51861_addpath_disabled_bird_1.5.0_patched.txt");
		Path enabledMrt = Path.of("test/dump_as51861_addpath_enabled_bird_1.5.0_patched.mrt");
		Path enabledTxt = Path.of("test/dump_as51861_addpath_enabled_bird_1.5.0_patched.txt");

		ByteArrayOutputStream outDisabled = new ByteArrayOutputStream();
		ByteArrayOutputStream errDisabled = new ByteArrayOutputStream();
		int rc1 = new MRT_BinaryToAscii().run(
				new String[]{disabledMrt.toString()},
				new PrintStream(outDisabled),
				new PrintStream(errDisabled));
		assertEquals(0, rc1);
		assertEquals(Files.readString(disabledTxt), outDisabled.toString(StandardCharsets.UTF_8));

		ByteArrayOutputStream outEnabled = new ByteArrayOutputStream();
		ByteArrayOutputStream errEnabled = new ByteArrayOutputStream();
		int rc2 = new MRT_BinaryToAscii().run(
				new String[]{enabledMrt.toString()},
				new PrintStream(outEnabled),
				new PrintStream(errEnabled));
		assertEquals(0, rc2);
		assertEquals(Files.readString(enabledTxt), outEnabled.toString(StandardCharsets.UTF_8));

		// Test CLI filtering (-6, -v, -t, -o, -P, -p, -h)
		ByteArrayOutputStream filteredOut = new ByteArrayOutputStream();
		int rcFilter = new MRT_BinaryToAscii().run(
				new String[]{"-6", "-v", "-p", "fec0::a:cf:0:1", "-P", "2404:0:2000::/36", "-t", "51861",
						disabledMrt.toString()},
				new PrintStream(filteredOut),
				new PrintStream(new ByteArrayOutputStream()));
		assertEquals(0, rcFilter);
		assertTrue(filteredOut.toString(StandardCharsets.UTF_8).contains("2404:0:2000::/36"));

		ByteArrayOutputStream ipv4OnlyOut = new ByteArrayOutputStream();
		assertEquals(0, new MRT_BinaryToAscii().run(
				new String[]{"-4", disabledMrt.toString()},
				new PrintStream(ipv4OnlyOut),
				new PrintStream(new ByteArrayOutputStream())));
		assertEquals("", ipv4OnlyOut.toString(StandardCharsets.UTF_8));

		// -4 and -6 together fails with exit code 1
		assertEquals(1, new MRT_BinaryToAscii().run(
				new String[]{"-4", "-6", disabledMrt.toString()},
				new PrintStream(new ByteArrayOutputStream()),
				new PrintStream(new ByteArrayOutputStream())));
		// -h returns 0
		assertEquals(0, new MRT_BinaryToAscii().run(
				new String[]{"-h"},
				new PrintStream(new ByteArrayOutputStream()),
				new PrintStream(new ByteArrayOutputStream())));
	}
}
