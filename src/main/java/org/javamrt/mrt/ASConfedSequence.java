// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Represents a BGP AS_CONFED_SEQUENCE path segment.
 */
public class ASConfedSequence extends AS {
	private final List<AS> asList;

	public ASConfedSequence(List<AS> asList) {
		Objects.requireNonNull(asList, "asList");
		this.asList = new ArrayList<>(asList);
	}

	public List<AS> getASList() {
		return List.copyOf(asList);
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (other == null || getClass() != other.getClass()) {
			return false;
		}
		ASConfedSequence that = (ASConfedSequence) other;
		return this.asList.equals(that.asList);
	}

	@Override
	public int hashCode() {
		return Objects.hash(getClass(), asList);
	}

	@Override
	public String toString() {
		StringBuilder sb = new StringBuilder("[");
		for (AS as : asList) {
			sb.append(' ').append(as);
		}
		sb.append(" ]");
		return sb.toString();
	}
}
