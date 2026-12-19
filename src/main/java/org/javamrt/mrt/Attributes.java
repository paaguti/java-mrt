// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Objects;

import org.javamrt.utils.Debug;
import org.javamrt.utils.RecordAccess;

/**
 * Container and zero-copy slice decoder for BGP path attributes in UPDATE and TABLE_DUMP records.
 */
public class Attributes {
	private static final NextHop DEFAULT_NEXT_HOP = new NextHop();

	private String toStr = null;
	private final Attribute[] attributes = new Attribute[MRTConstants.ATTRIBUTE_TOTAL + 1];

	public boolean hasAS4PathBug = false;
	public boolean hasASPATHLimit = false;

	public Attributes(byte[] record, int attrLen, int attrPos, int attrBytes, boolean addPath)
			throws AttributeException, BGPFileReaderException, PrefixMaskException,
			RFC4893Exception, UnknownHostException {
		Objects.requireNonNull(record, "record");
		if (attrBytes != 2 && attrBytes != 4) {
			throw new AttributeException("Attributes needs attrBytes 2 or 4 (not %d)", attrBytes);
		}
		decode(record, attrLen, attrPos, attrBytes, addPath);
	}

	public Attributes(byte[] record, int attrLen, int attrPos, boolean addPath)
			throws AttributeException, BGPFileReaderException, PrefixMaskException,
			RFC4893Exception, UnknownHostException {
		Objects.requireNonNull(record, "record");
		decode(record, attrLen, attrPos, 2, addPath);
	}

	private void decode(byte[] record, int attrLen, int attrPos, int attrBytes, boolean addPath)
			throws AttributeException, BGPFileReaderException, PrefixMaskException,
			RFC4893Exception, UnknownHostException {
		if (attrLen < 0 || attrPos < 0 || attrPos + attrLen > record.length) {
			throw new AttributeException(
					"Attribute block out of bounds: pos=%d, len=%d, recordLen=%d",
					attrPos, attrLen, record.length);
		}

		attributes[MRTConstants.ATTRIBUTE_NEXT_HOP] = DEFAULT_NEXT_HOP;

		int here = attrPos;
		int end = attrPos + attrLen;

		if (Debug.compileDebug) {
			Debug.printf("Attributes(...,%d,%d,%d)%n", attrLen, attrPos, attrBytes);
		}

		while (here < end) {
			if (here + 3 > end) {
				throw new AttributeException("Truncated attribute header at offset %d", here);
			}
			int flag = RecordAccess.getU8(record, here);
			int type = RecordAccess.getU8(record, here + 1);
			int len;
			int dato;

			if ((flag & MRTConstants.BGP_ATTR_FLAG_EXTLEN) == 0) {
				len = RecordAccess.getU8(record, here + 2);
				dato = here + 3;
			} else {
				if (here + 4 > end) {
					throw new AttributeException("Truncated extended-length attribute header at offset %d", here);
				}
				len = RecordAccess.getU16(record, here + 2);
				dato = here + 4;
			}

			if (dato + len > end) {
				throw new AttributeException(
						"Attribute length %d at offset %d exceeds attribute block end %d",
						len, dato, end);
			}

			here = dato + len;

			if (Debug.compileDebug) {
				Debug.printf("Flag = 0x%02x(%s) type = %02d Len=%d%n", flag,
						MRTConstants.attrFlags((byte) flag), type, len);
			}

			switch (type) {
				case MRTConstants.AS_PATH ->
						attributes[MRTConstants.ATTRIBUTE_AS_PATH] = new ASPath(record, dato, len, attrBytes);
				case MRTConstants.ORIGIN ->
						attributes[MRTConstants.ATTRIBUTE_ORIGIN] = new AttrOrigin(record, dato, len);
				case MRTConstants.NEXT_HOP ->
						attributes[MRTConstants.ATTRIBUTE_NEXT_HOP] = new NextHop(record, dato, len);
				case MRTConstants.LOCAL_PREF ->
						attributes[MRTConstants.ATTRIBUTE_LOCAL_PREF] = new LocalPref(record, dato, len);
				case MRTConstants.MULTI_EXIT ->
						attributes[MRTConstants.ATTRIBUTE_MULTI_EXIT] = new Med(record, dato, len);
				case MRTConstants.COMMUNITY ->
						attributes[MRTConstants.ATTRIBUTE_COMMUNITY] = new Community(record, dato, len);
				case MRTConstants.ATOMIC_AGGREGATE ->
						attributes[MRTConstants.ATTRIBUTE_ATOMIC_AGGREGATE] = new AtomAggr();
				case MRTConstants.AGGREGATOR ->
						attributes[MRTConstants.ATTRIBUTE_AGGREGATOR] = new Aggregator(record, dato, len, attrBytes);
				case MRTConstants.ORIGINATOR_ID ->
						attributes[MRTConstants.ATTRIBUTE_ORIGINATOR_ID] = new OriginatorID(record, dato, len);
				case MRTConstants.CLUSTER_LIST ->
						attributes[MRTConstants.ATTRIBUTE_CLUSTER_LIST] = new ClusterList(record, dato, len);
				case MRTConstants.DPA ->
						attributes[MRTConstants.ATTRIBUTE_DPA] = new Dpa(record, dato, len);
				case MRTConstants.ADVERTISER ->
						attributes[MRTConstants.ATTRIBUTE_ADVERTISER] = new Advertiser(record, dato, len);
				case MRTConstants.CLUSTER_ID ->
						attributes[MRTConstants.ATTRIBUTE_CLUSTER_ID] = new ClusterId(record, dato, len);
				case MRTConstants.MP_REACH -> {
					MpReach mpReach = new MpReach(record, dato, len, addPath);
					attributes[MRTConstants.ATTRIBUTE_MP_REACH] = mpReach;
					if (!mpReach.getNextHops().isEmpty()) {
						InetAddress nhia = mpReach.getNextHops().getFirst();
						if (nhia != null) {
							attributes[MRTConstants.ATTRIBUTE_NEXT_HOP] = new NextHop(nhia);
						}
					}
				}
				case MRTConstants.MP_UNREACH ->
						attributes[MRTConstants.ATTRIBUTE_MP_UNREACH] = new MpUnReach(record, dato, len, addPath);
				case MRTConstants.EXT_COMMUNITIES ->
						attributes[MRTConstants.ATTRIBUTE_EXT_COMMUNITIES] = new ExtCommunities(record, dato, len);
				case MRTConstants.AS4_PATH -> {
					if (len == 0) {
						hasAS4PathBug = true;
					} else {
						RFC4893.replaceAS23456(record, dato, len,
								(ASPath) attributes[MRTConstants.ATTRIBUTE_AS_PATH]);
					}
				}
				case MRTConstants.AS4_AGGREGATOR ->
						attributes[MRTConstants.ATTRIBUTE_AGGREGATOR] = new Aggregator(record, dato, len, 4);
				case MRTConstants.LARGE_COMMUNITY ->
						attributes[MRTConstants.ATTRIBUTE_LARGE_COMMUNITY] = new LargeCommunity(record, dato, len);
				case MRTConstants.ATTRIBUTE_ASPATHLIMIT -> {
					attributes[MRTConstants.ATTRIBUTE_ASPATHLIMIT] = new ASPathLimit(record, dato, len);
					this.hasASPATHLimit = true;
				}
				default -> throw new AttributeException(type);
			}
		}
	}

	public Attribute getAttribute(int index) {
		return attributes[index];
	}

	@Override
	public String toString() {
		if (toStr != null) {
			return toStr;
		}
		StringBuilder sb = new StringBuilder(128);
		for (int i = MRTConstants.ATTRIBUTE_AS_PATH; i <= MRTConstants.ATTRIBUTE_TOTAL; i++) {
			Attribute attr = attributes[i];
			if (attr != null) {
				sb.append(attr);
			} else if (i == MRTConstants.ATTRIBUTE_LOCAL_PREF || i == MRTConstants.ATTRIBUTE_MULTI_EXIT) {
				sb.append('0');
			} else if (i == MRTConstants.ATTRIBUTE_ATOMIC_AGGREGATE) {
				sb.append("NAG");
			}
			sb.append('|');
		}
		toStr = sb.toString();
		return toStr;
	}

	public ASPath getASPath() {
		return (ASPath) attributes[MRTConstants.ATTRIBUTE_AS_PATH];
	}

	public Community getCommunity() {
		Community result = (Community) attributes[MRTConstants.ATTRIBUTE_COMMUNITY];
		return (result != null) ? result : Community.empty();
	}

	public LargeCommunity getLargeCommunity() {
		LargeCommunity result = (LargeCommunity) attributes[MRTConstants.ATTRIBUTE_LARGE_COMMUNITY];
		return (result != null) ? result : LargeCommunity.empty();
	}

	public Med getMed() {
		Med result = (Med) attributes[MRTConstants.ATTRIBUTE_MULTI_EXIT];
		return (result != null) ? result : new Med(0);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o instanceof Attributes other) {
			return Arrays.equals(this.attributes, other.attributes);
		}
		return false;
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(this.attributes);
	}
}
