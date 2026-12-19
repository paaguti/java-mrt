// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

import java.util.Objects;

import org.javamrt.utils.Debug;
import org.javamrt.utils.RecordAccess;

/**
 * Replaces AS_TRANS (23456) placeholders in AS_PATH using AS4_PATH per RFC 4893 / RFC 6793.
 *
 * @author paag
 */
public final class RFC4893 {

	private RFC4893() {
	}

	public static void replaceAS23456(byte[] buffer, ASPath aspath)
			throws RFC4893Exception, AttributeException {
		Objects.requireNonNull(buffer, "buffer");
		replaceAS23456(buffer, 0, buffer.length, aspath);
	}

	static void replaceAS23456(byte[] buffer, int offset, int length, ASPath aspath)
			throws RFC4893Exception, AttributeException {
		Objects.requireNonNull(buffer, "buffer");
		Objects.checkFromIndexSize(offset, length, buffer.length);
		if (Debug.compileDebug) {
			Debug.printf("ASPATH = %s%nAS4PATH attribute:%n", String.valueOf(aspath));
			RecordAccess.dump(Debug.debugStream, buffer, offset, length);
		}

		if (length == 0) {
			return;
		}
		if (aspath == null) {
			throw new AttributeException("AS4PATH for undefined ASPATH");
		}

		ASPath as4path = new ASPath(buffer, offset, length, 4);

		for (AS as4 : as4path.path) {
			if (as4 instanceof ASConfedSet || as4 instanceof ASConfedSequence) {
				throw new RFC4893Exception(MRTConstants.asConfedSequence, aspath, as4path);
			}
		}

		if (aspath.length() < as4path.length()) {
			return;
		}

		int asElement = aspath.length() - as4path.length();
		aspath.getPath().subList(asElement, aspath.length()).clear();
		aspath.getPath().addAll(as4path.getPath());
		aspath.mkPrependers();
	}
}
