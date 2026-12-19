// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Protocol constants and formatting helpers for MRT (RFC 6396 / RFC 8050) and BGP-4.
 */
public final class MRTConstants {

	private static final Pattern IPV6_ZERO_RUN = Pattern.compile(":0(:0)+");
	private static final Pattern IPV6_LEADING_ZERO = Pattern.compile("^0:");
	private static final Pattern IPV6_TRIPLE_COLON = Pattern.compile(":::");

	private MRTConstants() {
	}

	/**
	 * AS_PATH segment types.
	 */
	public static final int asSet = 1;
	public static final int asSequence = 2;
	public static final int asConfedSet = 3;
	public static final int asConfedSequence = 4;

	public static String asPathString(int type) {
		return switch (type) {
			case asSet -> "asSet";
			case asSequence -> "asSequence";
			case asConfedSet -> "asConfedSet";
			case asConfedSequence -> "asConfedSequence";
			default -> "unknown ASPATH Type";
		};
	}

	public static final byte BGP_ATTR_FLAG_OPTIONAL = (byte) 0x80;
	public static final byte BGP_ATTR_FLAG_TRANS = (byte) 0x40;
	public static final byte BGP_ATTR_FLAG_PARTIAL = (byte) 0x20;
	public static final byte BGP_ATTR_FLAG_EXTLEN = (byte) 0x10;

	public static final byte ORIGIN = 1;
	public static final byte AS_PATH = 2;
	public static final byte NEXT_HOP = 3;
	public static final byte MULTI_EXIT = 4;
	public static final byte LOCAL_PREF = 5;
	public static final byte ATOMIC_AGGREGATE = 6;
	public static final byte AGGREGATOR = 7;
	public static final byte COMMUNITY = 8;
	public static final byte ORIGINATOR_ID = 9;
	public static final byte CLUSTER_LIST = 10;
	public static final byte DPA = 11;
	public static final byte ADVERTISER = 12;
	public static final byte CLUSTER_ID = 13;
	public static final byte MP_REACH = 14;
	public static final byte MP_UNREACH = 15;
	public static final byte EXT_COMMUNITIES = 16;
	public static final byte AS4_PATH = 17;
	public static final byte AS4_AGGREGATOR = 18;
	public static final byte LARGE_COMMUNITY = 32;

	public static final int ATTRIBUTE_AS_PATH = 0;
	public static final int ATTRIBUTE_ORIGIN = 1;
	public static final int ATTRIBUTE_NEXT_HOP = 2;
	public static final int ATTRIBUTE_LOCAL_PREF = 3;
	public static final int ATTRIBUTE_MULTI_EXIT = 4;
	public static final int ATTRIBUTE_COMMUNITY = 5;
	public static final int ATTRIBUTE_ATOMIC_AGGREGATE = 6;
	public static final int ATTRIBUTE_AGGREGATOR = 7;
	public static final int ATTRIBUTE_ORIGINATOR_ID = 8;
	public static final int ATTRIBUTE_CLUSTER_LIST = 9;
	public static final int ATTRIBUTE_DPA = 10;
	public static final int ATTRIBUTE_ADVERTISER = 11;
	public static final int ATTRIBUTE_CLUSTER_ID = 12;
	public static final int ATTRIBUTE_MP_REACH = 13;
	public static final int ATTRIBUTE_MP_UNREACH = 14;
	public static final int ATTRIBUTE_EXT_COMMUNITIES = 15;
	public static final int ATTRIBUTE_AS4_PATH = 16;
	public static final int ATTRIBUTE_AS4_AGGREGATOR = 17;
	public static final int ATTRIBUTE_LARGE_COMMUNITY = 18;
	public static final int ATTRIBUTE_ASPATHLIMIT = 21;
	public static final int ATTRIBUTE_TOTAL = 22;

	public static final int AFI_IPv4 = 1;
	public static final int AFI_IPv6 = 2;
	public static final int AFI_MAX = AFI_IPv6;

	public static final int SAFI_UNICAST = 1;
	public static final int SAFI_MULTICAST = 2;
	public static final int SAFI_UNICAST_MULTICAST = 3;
	public static final int SAFI_MAX = SAFI_UNICAST_MULTICAST;

	public static final int TABLE_DUMP = 12;

	public static final int TABLE_DUMP_v2 = 13;
	public static final int PEER_INDEX_TABLE = 1;
	public static final int RIB_IPV4_UNICAST = 2;
	public static final int RIB_IPV4_MULTICAST = 3;
	public static final int RIB_IPV6_UNICAST = 4;
	public static final int RIB_IPV6_MULTICAST = 5;
	public static final int RIB_GENERIC = 6;
	public static final int RIB_GEO_PEER_TABLE = 7;
	public static final int RIB_IPV4_UNICAST_ADDPATH = 8;
	public static final int RIB_IPV4_MULTICAST_ADDPATH = 9;
	public static final int RIB_IPV6_UNICAST_ADDPATH = 10;
	public static final int RIB_IPV6_MULTICAST_ADDPATH = 11;
	public static final int RIB_GENERIC_AP = 12;

	public static final int BGP4MP = 16;
	public static final int BGP4MP_ET = 17;
	public static final int BGP4MP_STATE_CHANGE = 0;
	public static final int BGP4MP_MESSAGE = 1;
	public static final int BGP4MP_ENTRY = 2;
	public static final int BGP4MP_SNAPSHOT = 3;
	public static final int BGP4MP_MESSAGE_AS4 = 4;
	public static final int BGP4MP_STATE_CHANGE_AS4 = 5;
	public static final int BGP4MP_MESSAGE_LOCAL = 6;
	public static final int BGP4MP_MESSAGE_LOCAL_AS4 = 7;
	public static final int BGP4MP_MESSAGE_ADDPATH = 8;
	public static final int BGP4MP_MESSAGE_AS4_ADDPATH = 9;
	public static final int BGP4MP_MESSAGE_LOCAL_ADDPATH = 10;
	public static final int BGP4MP_MESSAGE_LOCAL_AS4_ADDPATH = 11;

	public static final int BGP4MSG_OPEN = 1;
	public static final int BGP4MSG_UPDATE = 2;
	public static final int BGP4MSG_NOTIFICATION = 3;
	public static final int BGP4MSG_KEEPALIVE = 4;
	public static final int BGP4MSG_REFRESH = 5;

	public static String mpSubType(int s) {
		return switch (s) {
			case BGP4MP_STATE_CHANGE -> "BGP4MP_STATE_CHANGE";
			case BGP4MP_MESSAGE -> "BGP4MP_MESSAGE";
			case BGP4MP_MESSAGE_ADDPATH -> "BGP4MP_MESSAGE_ADDPATH";
			case BGP4MP_ENTRY -> "BGP4MP_ENTRY";
			case BGP4MP_SNAPSHOT -> "BGP4MP_SNAPSHOT";
			case BGP4MP_MESSAGE_AS4 -> "BGP4MP_MESSAGE_AS4";
			case BGP4MP_MESSAGE_AS4_ADDPATH -> "BGP4MP_MESSAGE_AS4_ADDPATH";
			case BGP4MP_STATE_CHANGE_AS4 -> "BGP4MP_STATE_CHANGE_AS4";
			case BGP4MP_MESSAGE_LOCAL -> "BGP4MP_MESSAGE_LOCAL";
			case BGP4MP_MESSAGE_LOCAL_AS4 -> "BGP4MP_MESSAGE_LOCAL_AS4";
			case BGP4MP_MESSAGE_LOCAL_ADDPATH -> "BGP4MP_MESSAGE_LOCAL_ADDPATH";
			case BGP4MP_MESSAGE_LOCAL_AS4_ADDPATH -> "BGP4MP_MESSAGE_LOCAL_AS4_ADDPATH";
			default -> "BGP4MP_UNKNOWN";
		};
	}

	public static String attrFlags(byte attr) {
		StringBuilder result = new StringBuilder(36);
		if ((attr & BGP_ATTR_FLAG_OPTIONAL) != 0) result.append("OPTIONAL ");
		if ((attr & BGP_ATTR_FLAG_TRANS) != 0) result.append("TRANSITIVE ");
		if ((attr & BGP_ATTR_FLAG_PARTIAL) != 0) result.append("PARTIAL ");
		if ((attr & BGP_ATTR_FLAG_EXTLEN) != 0) result.append("EXT_LEN ");
		if (!result.isEmpty()) {
			result.setLength(result.length() - 1);
		}
		return result.toString();
	}

	private static final String[] BGP_TYPES = {
			"BGP4MSG_UNKNOWN",
			"BGP4MSG_OPEN",
			"BGP4MSG_UPDATE",
			"BGP4MSG_NOTIFICATION",
			"BGP4MSG_KEEPALIVE",
			"BGP4MSG_REFRESH"
	};

	public static String bgpType(int bgpType) {
		if (bgpType >= 0 && bgpType < BGP_TYPES.length) {
			return BGP_TYPES[bgpType];
		}
		return BGP_TYPES[0];
	}

	/**
	 * Thread-safe UTC date formatter for MRT timestamps.
	 */
	public static final DateTimeFormatter MRT_DATE_FORMATTER =
			DateTimeFormatter.ofPattern("MM/dd/yy HH:mm:ss").withZone(ZoneOffset.UTC);

	/**
	 * Returns a textual representation of the {@link InetAddress}, compressing zero runs in IPv6 addresses.
	 *
	 * @param ia address to format
	 * @return formatted IPv4 or IPv6 address string
	 */
	public static String ipAddressString(InetAddress ia) {
		Objects.requireNonNull(ia, "ia");
		String raw = ia.getHostAddress();
		if (ia instanceof Inet4Address) {
			return raw;
		}
		String compressed = IPV6_ZERO_RUN.matcher(raw).replaceFirst("::");
		compressed = IPV6_LEADING_ZERO.matcher(compressed).replaceFirst("");
		return IPV6_TRIPLE_COLON.matcher(compressed).replaceFirst("::");
	}
}
