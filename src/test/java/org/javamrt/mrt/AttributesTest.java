package org.javamrt.mrt;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.net.InetAddress;

import org.junit.jupiter.api.Test;

class AttributesTest {

	@Test
	void individualAttributeDecodersAndValidation() throws Exception {
		// ORIGIN
		AttrOrigin igp = new AttrOrigin(new byte[]{0});
		AttrOrigin egp = new AttrOrigin(new byte[]{1});
		AttrOrigin inc = new AttrOrigin(new byte[]{2});
		assertEquals("IGP", igp.toString());
		assertEquals("EGP", egp.toString());
		assertEquals("INCOMPLETE", inc.toString());
		assertEquals(0, igp.getAttrOrigin());
		assertEquals(igp, new AttrOrigin(new byte[]{0}));
		assertEquals(igp.hashCode(), new AttrOrigin(new byte[]{0}).hashCode());
		assertThrows(AttributeException.class, () -> new AttrOrigin(new byte[0]));

		// LOCAL_PREF & MED & ORIGINATOR_ID
		LocalPref lp = new LocalPref(new byte[]{0, 0, 0, 100});
		assertEquals(100L, lp.getLocalPref());
		assertEquals("100", lp.toString());
		assertEquals(lp, new LocalPref(100));
		assertEquals(lp.hashCode(), new LocalPref(100).hashCode());
		assertThrows(AttributeException.class, () -> new LocalPref(new byte[2]));

		Med med = new Med(new byte[]{0, 0, 0, 50});
		assertEquals(50L, med.getMed());
		assertEquals("50", med.toString());
		assertEquals(med, new Med(50));
		assertEquals(med.hashCode(), new Med(50).hashCode());
		assertThrows(AttributeException.class, () -> new Med(new byte[3]));

		OriginatorID oid = new OriginatorID(new byte[]{10, 0, 0, 1});
		assertEquals(0x0a000001L, oid.originatorId());
		assertEquals(oid, new OriginatorID(new byte[]{10, 0, 0, 1}));
		assertEquals(oid.hashCode(), new OriginatorID(new byte[]{10, 0, 0, 1}).hashCode());
		assertThrows(AttributeException.class, () -> new OriginatorID(new byte[1]));

		// ATOMIC_AGGREGATE & AGGREGATOR
		AtomAggr ag = new AtomAggr();
		assertEquals("AG", ag.getAtomAggr());
		assertEquals(ag, new AtomAggr());
		assertEquals(ag.hashCode(), new AtomAggr().hashCode());

		Aggregator agg2 = new Aggregator(new byte[]{0, 100, 10, 0, 0, 1}, 2);
		assertEquals("100 10.0.0.1", agg2.toString());
		assertEquals(new AS(100), agg2.getAs());
		assertEquals(InetAddress.getByName("10.0.0.1"), agg2.getIP());
		assertEquals(agg2, new Aggregator(new byte[]{0, 100, 10, 0, 0, 1}));
		assertThrows(AttributeException.class, () -> new Aggregator(new byte[]{1, 2, 3}, 2));

		// ADVERTISER, DPA, CLUSTER_ID, CLUSTER_LIST, AS_PATHLIMIT
		Advertiser adv = new Advertiser(new byte[]{1, 0, 42});
		assertEquals("1:42", adv.toString());
		assertEquals(1, adv.getVersion());
		assertEquals(42, adv.getClusterId());
		assertEquals(adv, new Advertiser(new byte[]{1, 0, 42}));
		assertThrows(AttributeException.class, () -> new Advertiser(new byte[2]));

		Dpa dpa = new Dpa(new byte[]{0, 10, 0, 0, 0, 20});
		assertEquals("10:20", dpa.toString());
		assertEquals(dpa, new Dpa(new byte[]{0, 10, 0, 0, 0, 20}));
		assertThrows(AttributeException.class, () -> new Dpa(new byte[4]));

		ClusterId cid = new ClusterId(new byte[]{0, 1, 0, 2});
		assertEquals("1:2", cid.toString());
		assertEquals(cid, new ClusterId(new byte[]{0, 1, 0, 2}));
		assertThrows(AttributeException.class, () -> new ClusterId(new byte[3]));

		ClusterList clist = new ClusterList(new byte[]{1, 1, 1, 1, 2, 2, 2, 2});
		assertEquals("1.1.1.1 2.2.2.2 ", clist.toString());
		assertEquals(2, clist.getClusterList().length);
		assertEquals(clist, new ClusterList(new byte[]{1, 1, 1, 1, 2, 2, 2, 2}));
		assertThrows(AttributeException.class, () -> new ClusterList(new byte[5]));

		ASPathLimit limit = new ASPathLimit(new byte[]{10, 0, 0, (byte) 0xfd, (byte) 0xe9});
		assertEquals(10, limit.getLimit());
		assertEquals(new AS(65001), limit.getLimitAS());
		assertEquals("ASPath_LIMIT 10 by 65001", limit.toString());
		assertThrows(AttributeException.class, () -> new ASPathLimit(new byte[4]));

		// NEXT_HOP
		NextHop nhDef = new NextHop(new byte[]{0, 0, 0, 0});
		assertTrue(nhDef.isDefault());
		assertEquals("0.0.0.0", nhDef.toString());
		assertThrows(AttributeException.class, () -> new NextHop(new byte[3]));
	}

	@Test
	void communityAndExtendedCommunitiesDecodeAllEntriesAndWellKnownValues() throws Exception {
		Community comm = new Community(new byte[]{
				(byte) 0xff, (byte) 0xff, (byte) 0xff, 0x01,
				(byte) 0xff, (byte) 0xff, (byte) 0xff, 0x02,
				(byte) 0xff, (byte) 0xff, (byte) 0xff, 0x03,
				(byte) 0xff, (byte) 0xff, (byte) 0xff, 0x04,
				(byte) 0xfd, (byte) 0xe9, 0x00, 0x64
		});
		assertEquals("no_export no_advertise no_export_subconfed no_peer 65001:100", comm.toString());
		assertEquals("", Community.empty().toString());
		assertNotEquals(Community.empty(), comm);
		assertEquals(Community.empty(), Community.empty());
		assertThrows(AttributeException.class, () -> new Community(new byte[3]));

		// Extended communities: 2-byte AS + IPv4 + 4-byte AS
		ExtCommunities ext = new ExtCommunities(new byte[]{
				0x00, 0x02, 0x00, 0x64, 0x00, 0x00, 0x00, (byte) 200,
				0x01, 0x02, (byte) 192, 0, 2, 1, 0, 10,
				0x02, 0x02, 0x00, 0x01, 0x00, 0x02, 0x00, 0x05
		});
		assertEquals("100:200 192.0.2.1:10 1.2:5", ext.toString());
		assertThrows(AttributeException.class, () -> new ExtCommunities(new byte[0]));
		assertThrows(AttributeException.class, () -> new ExtCommunities(new byte[7]));
	}

	@Test
	void attributesBlockDecodingExtendedLenAndValidation() throws Exception {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		// ORIGIN (type 1, len 1, val 0)
		baos.write(new byte[]{0x40, MRTConstants.ORIGIN, 1, 0});
		// AS_PATH (type 2, extlen, len 6, SEQ len=2 [65001, 23456])
		baos.write(new byte[]{0x50, MRTConstants.AS_PATH, 0, 6, 2, 2, (byte) 0xfd, (byte) 0xe9, 0x5b, (byte) 0xa0});
		// NEXT_HOP (type 3, len 4, 192.0.2.1)
		baos.write(new byte[]{0x40, MRTConstants.NEXT_HOP, 4, (byte) 192, 0, 2, 1});
		// ATOMIC_AGGREGATE (type 6, len 0)
		baos.write(new byte[]{0x40, MRTConstants.ATOMIC_AGGREGATE, 0});
		// AS4_PATH (type 17, len 6, SEQ len=1 [3.335])
		baos.write(new byte[]{(byte) 0xc0, MRTConstants.AS4_PATH, 6, 2, 1, 0, 3, 1, 79});
		// AS4_AGGREGATOR (type 18, len 8, 3.335 192.0.2.2)
		baos.write(new byte[]{(byte) 0xc0, MRTConstants.AS4_AGGREGATOR, 8, 0, 3, 1, 79, (byte) 192, 0, 2, 2});
		// AS_PATHLIMIT (type 21, len 5)
		baos.write(new byte[]{(byte) 0xc0, (byte) MRTConstants.ATTRIBUTE_ASPATHLIMIT, 5, 16, 0, 0, (byte) 0xfd, (byte) 0xe9});

		byte[] raw = baos.toByteArray();
		Attributes attrs = new Attributes(raw, raw.length, 0, 2, false);
		assertEquals("65001 3.335", attrs.getASPath().toString());
		assertTrue(attrs.hasASPATHLimit);
		assertFalse(attrs.hasAS4PathBug);
		assertEquals(0L, attrs.getMed().getMed());
		assertEquals(Community.empty(), attrs.getCommunity());
		assertEquals(attrs, new Attributes(raw, raw.length, 0, 2, false));
		assertEquals(attrs.hashCode(), new Attributes(raw, raw.length, 0, 2, false).hashCode());

		// Empty AS4_PATH sets hasAS4PathBug
		byte[] emptyAs4 = new byte[]{(byte) 0xc0, MRTConstants.AS4_PATH, 0};
		Attributes bugAttrs = new Attributes(emptyAs4, emptyAs4.length, 0, false);
		assertTrue(bugAttrs.hasAS4PathBug);

		// Invalid attrBytes, truncated attr, unknown type
		assertThrows(AttributeException.class, () -> new Attributes(raw, raw.length, 0, 3, false));
		assertThrows(AttributeException.class, () -> new Attributes(raw, raw.length + 1, 0, 2, false));
		assertThrows(AttributeException.class, () -> new Attributes(new byte[]{0x40, 99, 0}, 3, 0, 2, false));
	}
}
