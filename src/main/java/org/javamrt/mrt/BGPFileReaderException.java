// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

/**
 * Exception thrown when reading or parsing an MRT stream encounters structural errors or unsupported record types.
 */
public class BGPFileReaderException extends Exception {

	private static final long serialVersionUID = 1L;

	public BGPFileReaderException(String message) {
		super(message);
	}

	public BGPFileReaderException(String message, byte[] header) {
		super(message);
	}

	public BGPFileReaderException(String message, Throwable cause) {
		super(message, cause);
	}
}
