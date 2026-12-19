// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Represents a BGP AS_SET path segment.
 */
public class ASSet extends AS {
	protected final List<AS> asSet;

	public ASSet(List<AS> asList) {
		Objects.requireNonNull(asList, "asList");
		this.asSet = new ArrayList<>(asList);
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (other == null || getClass() != other.getClass()) {
			return false;
		}
		ASSet that = (ASSet) other;
		return this.asSet.equals(that.asSet);
	}

	@Override
	public int hashCode() {
		return Objects.hash(getClass(), asSet);
	}

	public List<AS> getASList() {
		return List.copyOf(this.asSet);
	}

	public int asSetSize() {
		return this.asSet.size();
	}

	@Override
	public boolean is4Byte() {
		for (AS as : this.asSet) {
			if (as.is4Byte()) {
				return true;
			}
		}
		return false;
	}

	public AS getAS(int i) {
		return this.asSet.get(i);
	}

	@Override
	public String toString() {
		if (this.asSet.isEmpty()) {
			return "()";
		}
		StringBuilder sb = new StringBuilder("(");
		for (int i = 0; i < asSet.size(); i++) {
			if (i > 0) {
				sb.append(' ');
			}
			sb.append(asSet.get(i));
		}
		sb.append(')');
		return sb.toString();
	}
}
