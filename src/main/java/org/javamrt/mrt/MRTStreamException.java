// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

/**
 * Unchecked exception thrown by {@link BGPFileReader#iterator()} and {@link BGPFileReader#stream()}
 * when reading or parsing an MRT stream fails.
 */
public class MRTStreamException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public MRTStreamException(String message, Throwable cause) {
		super(message, cause);
	}
}
