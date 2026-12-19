// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Objects;

import org.javamrt.utils.RecordAccess;

/**
 * Represents the BGP CLUSTER_LIST path attribute (RFC 4456).
 */
public class ClusterList implements Attribute {
	protected final InetAddress[] clusterList;

	public ClusterList(byte[] buffer) throws AttributeException, UnknownHostException {
		this(Objects.requireNonNull(buffer, "buffer"), 0, buffer.length);
	}

	ClusterList(byte[] record, int offset, int length) throws AttributeException, UnknownHostException {
		Objects.requireNonNull(record, "record");
		Objects.checkFromIndexSize(offset, length, record.length);
		if ((length % 4) != 0) {
			throw new AttributeException("CLUSTER_LIST length %d must be a multiple of 4", length);
		}
		this.clusterList = new InetAddress[length / 4];
		for (int i = 0; i < length; i += 4) {
			clusterList[i / 4] = InetAddress.getByAddress(RecordAccess.getBytes(record, offset + i, 4));
		}
	}

	public InetAddress[] getClusterList() {
		return Arrays.copyOf(clusterList, clusterList.length);
	}

	public boolean equals(ClusterList other) {
		return other != null && Arrays.equals(this.clusterList, other.clusterList);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o instanceof ClusterList other) {
			return equals(other);
		}
		return false;
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(clusterList);
	}

	@Override
	public String toString() {
		StringBuilder result = new StringBuilder();
		for (InetAddress addr : clusterList) {
			result.append(addr.getHostAddress()).append(' ');
		}
		return result.toString();
	}
}
