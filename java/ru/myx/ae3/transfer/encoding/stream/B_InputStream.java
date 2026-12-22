package ru.myx.ae3.transfer.encoding.stream;

import java.io.InputStream;

/** An input stream that reads the text of a "B" header word (RFC 2047), which is base64 text, and
 * gives the bytes it stands for, on top of another input stream. It reads like
 * {@link Base64InputStream}, which it extends.
 *
 * @author myx */
public class B_InputStream extends Base64InputStream {

	/** Creates a stream.
	 *
	 * @param in */
	public B_InputStream(final InputStream in) {

		super(in);
	}
}
