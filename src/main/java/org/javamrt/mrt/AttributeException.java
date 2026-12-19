// This file is part of java-mrt
// A library to parse MRT files

// This file is released under LGPL 3.0
// http://www.gnu.org/licenses/lgpl-3.0-standalone.html

package org.javamrt.mrt;

/**
 * Exception thrown when decoding malformed or unhandled BGP path attributes.
 *
 * @author paag
 */
public class AttributeException extends Exception {

	private static final long serialVersionUID = 1L;

	public AttributeException(String cause) {
		super(cause);
	}

	public AttributeException(int unhandledType) {
		super(String.format("Attribute TYPE %d (0x%02x) unhandled%n",
				unhandledType, unhandledType));
	}

	public AttributeException(String format, Object... objs) {
		super(String.format(format, objs));
	}
}
