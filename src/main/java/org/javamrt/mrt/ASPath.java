// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Represents a BGP AS_PATH attribute.
 *
 * @author paag
 */
public class ASPath implements Attribute, Comparable<ASPath> {
	protected List<AS> path;
	private List<AS> prependers;

	public ASPath() {
		this.path = new ArrayList<>();
		this.prependers = null;
	}

	ASPath(byte[] buffer) throws AttributeException {
		this(Objects.requireNonNull(buffer, "buffer"), 0, buffer.length, 2);
	}

	ASPath(byte[] buffer, int asSize) throws AttributeException {
		this(Objects.requireNonNull(buffer, "buffer"), 0, buffer.length, asSize);
	}

	ASPath(byte[] buffer, int offset, int length, int asSize) throws AttributeException {
		Objects.requireNonNull(buffer, "buffer");
		Objects.checkFromIndexSize(offset, length, buffer.length);
		decode(buffer, offset, offset + length, asSize);
	}

	private void decode(byte[] buffer, int start, int end, int asSize) throws AttributeException {
		this.path = new ArrayList<>();
		int offset = start;
		while (offset < end) {
			ASPathSegment segment = new ASPathSegment(buffer, offset, end, asSize);
			switch (segment.bType()) {
				case MRTConstants.asSequence -> this.path.addAll(segment.getASList());
				case MRTConstants.asSet -> {
					AS single = segment.getAS();
					if (single != null) {
						this.path.add(single);
					} else {
						this.path.add(new ASSet(segment.getASList()));
					}
				}
				case MRTConstants.asConfedSequence -> this.path.add(new ASConfedSequence(segment.getASList()));
				case MRTConstants.asConfedSet -> this.path.add(new ASConfedSet(segment.getASList()));
				default -> throw new AttributeException(
						"Unknown ASPATH Segment Type = %d Len = %d",
						segment.bType(), segment.bLen());
			}
			offset += segment.bLen();
		}
		mkPrependers();
	}

	public AS get(int i) {
		if (i < 0 || i >= path.size()) {
			return null;
		}
		return path.get(i);
	}

	public void set(int index, AS element) {
		path.set(index, Objects.requireNonNull(element, "element"));
		mkPrependers();
	}

	public void append(AS as) {
		add(as);
	}

	public void add(AS as) {
		Objects.requireNonNull(as, "as");
		path.add(as);
		refreshPrependers(as);
	}

	public List<AS> getPath() {
		return this.path;
	}

	public int length() {
		return path.size();
	}

	public List<AS> getPrependers() {
		return prependers;
	}

	public boolean hasAsPathPrepend() {
		return prependers != null && !prependers.isEmpty();
	}

	public void mkPrependers() {
		this.prependers = null;
		int size = this.path.size();
		if (size < 2) {
			return;
		}
		Set<AS> seen = new HashSet<>(size * 2);
		Set<AS> added = null;
		for (AS as : this.path) {
			if (!seen.add(as)) {
				if (this.prependers == null) {
					this.prependers = new ArrayList<>();
					added = new HashSet<>();
				}
				if (added.add(as)) {
					this.prependers.add(as);
				}
			}
		}
	}

	private void refreshPrependers(AS ultimo) {
		if (this.path.indexOf(ultimo) == this.path.lastIndexOf(ultimo)) {
			return;
		}
		if (this.prependers == null) {
			this.prependers = new ArrayList<>();
		}
		if (!this.prependers.contains(ultimo)) {
			this.prependers.add(ultimo);
		}
	}

	public int indexOf(AS as) {
		return this.path.indexOf(as);
	}

	public int lastIndexOf(AS as) {
		return this.path.lastIndexOf(as);
	}

	public boolean contains(AS as) {
		return this.path.contains(as);
	}

	@Override
	public String toString() {
		if (this.path.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder(this.path.size() * 7);
		for (int i = 0; i < this.path.size(); i++) {
			if (i > 0) {
				sb.append(' ');
			}
			sb.append(this.path.get(i));
		}
		return sb.toString();
	}

	public boolean equals(ASPath other) {
		return other != null && this.path.equals(other.path);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o instanceof ASPath other) {
			return this.path.equals(other.path);
		}
		return false;
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(this.path);
	}

	public boolean isGenerator(AS as) {
		if (as == null || this.path.isEmpty()) {
			return false;
		}
		return as.equals(this.path.getLast());
	}

	public AS generator() {
		if (this.path.isEmpty()) {
			return AS.NullAS;
		}
		return this.path.getLast();
	}

	public ASPath canonicalPath() {
		ASPath canonical = new ASPath();
		for (int i = 0; i < this.path.size(); i++) {
			AS as = this.path.get(i);
			canonical.add(as);
			i = this.path.lastIndexOf(as);
		}
		return canonical;
	}

	public boolean hasOriginPrepend() {
		if (this.prependers == null || this.path.isEmpty()) {
			return false;
		}
		return this.prependers.contains(this.generator());
	}

	@Override
	public int compareTo(ASPath aspath) {
		Objects.requireNonNull(aspath, "aspath");
		if (this.length() != aspath.length()) {
			return Integer.compare(this.length(), aspath.length());
		}
		for (int i = 0; i < this.length(); i++) {
			int cmp = this.get(i).compareTo(aspath.get(i));
			if (cmp != 0) {
				return cmp;
			}
		}
		return 0;
	}
}
