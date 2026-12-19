// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.net.InetAddress;
import java.util.Objects;

/**
 * Represents a BGP4MP_STATE_CHANGE or BGP4MP_STATE_CHANGE_AS4 MRT record.
 */
public class StateChange extends MRTRecord {

	private final InetAddress gatewayIP;
	private final AS gatewayAS;
	private final int oldState;
	private final int newState;

	public StateChange(
			long time,
			InetAddress gatewayIP,
			AS gatewayAS,
			int oldState,
			int newState) {
		this.time = time;
		this.gatewayIP = Objects.requireNonNull(gatewayIP, "gatewayIP");
		this.gatewayAS = Objects.requireNonNull(gatewayAS, "gatewayAS");
		this.oldState = oldState;
		this.newState = newState;
	}

	public InetAddress getPeerIP() {
		return this.gatewayIP;
	}

	@Override
	public InetAddress getPeer() {
		return this.gatewayIP;
	}

	@Override
	public AS getPeerAS() {
		return this.gatewayAS;
	}

	public int getOldState() {
		return this.oldState;
	}

	public int getNewState() {
		return this.newState;
	}

	@Override
	public String toString() {
		return "BGP4MP|" + this.time + "|STATE|"
				+ MRTConstants.ipAddressString(this.gatewayIP) + "|"
				+ this.gatewayAS + "|"
				+ this.oldState + "|" + this.newState;
	}
}
