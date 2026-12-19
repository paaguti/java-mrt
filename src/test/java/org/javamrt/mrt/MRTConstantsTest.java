package org.javamrt.mrt;

import static org.junit.jupiter.api.Assertions.*;

import java.net.InetAddress;

import org.junit.jupiter.api.Test;

class MRTConstantsTest {

	@Test
	void pathTypesAndSubtypes() {
		assertEquals("asSet", MRTConstants.asPathString(MRTConstants.asSet));
		assertEquals("asSequence", MRTConstants.asPathString(MRTConstants.asSequence));
		assertEquals("asConfedSet", MRTConstants.asPathString(MRTConstants.asConfedSet));
		assertEquals("asConfedSequence", MRTConstants.asPathString(MRTConstants.asConfedSequence));
		assertEquals("unknown ASPATH Type", MRTConstants.asPathString(99));

		assertEquals("BGP4MP_STATE_CHANGE", MRTConstants.mpSubType(MRTConstants.BGP4MP_STATE_CHANGE));
		assertEquals("BGP4MP_MESSAGE", MRTConstants.mpSubType(MRTConstants.BGP4MP_MESSAGE));
		assertEquals("BGP4MP_MESSAGE_ADDPATH", MRTConstants.mpSubType(MRTConstants.BGP4MP_MESSAGE_ADDPATH));
		assertEquals("BGP4MP_MESSAGE_AS4", MRTConstants.mpSubType(MRTConstants.BGP4MP_MESSAGE_AS4));
		assertEquals("BGP4MP_MESSAGE_AS4_ADDPATH", MRTConstants.mpSubType(MRTConstants.BGP4MP_MESSAGE_AS4_ADDPATH));
		assertEquals("BGP4MP_STATE_CHANGE_AS4", MRTConstants.mpSubType(MRTConstants.BGP4MP_STATE_CHANGE_AS4));
		assertEquals("BGP4MP_UNKNOWN", MRTConstants.mpSubType(999));

		assertEquals("BGP4MSG_UPDATE", MRTConstants.bgpType(MRTConstants.BGP4MSG_UPDATE));
		assertEquals("BGP4MSG_UNKNOWN", MRTConstants.bgpType(-1));
		assertEquals("BGP4MSG_UNKNOWN", MRTConstants.bgpType(99));
	}

	@Test
	void attrFlagsAndIpAddressFormatting() throws Exception {
		byte allFlags = (byte) (MRTConstants.BGP_ATTR_FLAG_OPTIONAL
				| MRTConstants.BGP_ATTR_FLAG_TRANS
				| MRTConstants.BGP_ATTR_FLAG_PARTIAL
				| MRTConstants.BGP_ATTR_FLAG_EXTLEN);
		assertEquals("OPTIONAL TRANSITIVE PARTIAL EXT_LEN", MRTConstants.attrFlags(allFlags));
		assertEquals("", MRTConstants.attrFlags((byte) 0));

		assertEquals("192.0.2.1", MRTConstants.ipAddressString(InetAddress.getByName("192.0.2.1")));
		assertEquals("fec0::a:cf:0:1", MRTConstants.ipAddressString(InetAddress.getByName("fec0:0:0:0:a:cf:0:1")));
		assertEquals("::1", MRTConstants.ipAddressString(InetAddress.getByName("::1")));
	}
}
