// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * Exception thrown when an IP prefix or mask length is invalid.
 */
public class PrefixMaskException extends Exception {

	private static final long serialVersionUID = 1L;

	public PrefixMaskException(byte[] addr, int mask) {
		super(buildDescription(addr, mask));
	}

	private static String buildDescription(byte[] addr, int mask) {
		if (addr == null) {
			return String.format("Mask length (%d) unfeasible for null address", mask);
		}
		try {
			return String.format("Mask length (%d) unfeasible for address %s",
					mask, InetAddress.getByAddress(addr).getHostAddress());
		} catch (UnknownHostException e) {
			StringBuilder sb = new StringBuilder("Impossible IP address [");
			for (int i = 0; i < addr.length; i++) {
				sb.append(String.format("%02x", addr[i]));
				sb.append(i == addr.length - 1 ? ']' : '.');
			}
			if (addr.length == 0) {
				sb.append(']');
			}
			return sb.toString();
		}
	}

	@Override
	public String toString() {
		return getMessage();
	}
}
