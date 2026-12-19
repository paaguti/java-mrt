// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

/**
 * Represents the BGP ATOMIC_AGGREGATE path attribute.
 */
public class AtomAggr implements Attribute {
	private static final String ATOM_AGGR = "AG";

	public AtomAggr() {
	}

	@Override
	public String toString() {
		return ATOM_AGGR;
	}

	public String getAtomAggr() {
		return ATOM_AGGR;
	}

	@Override
	public boolean equals(Object o) {
		return this == o || o instanceof AtomAggr;
	}

	@Override
	public int hashCode() {
		return ATOM_AGGR.hashCode();
	}
}
