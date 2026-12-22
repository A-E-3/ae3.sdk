package ru.myx.ae3.transfer.encoding.stream;

import java.io.OutputStream;

/** An output stream that writes what it is given as the text of a "B" header word (RFC 2047),
 * which is base64 text in one line with no line breaks, on top of another output stream. It writes
 * like {@link Base64OutputStream}, which it extends.
 *
 * @author myx */
public class B_OutputStream extends Base64OutputStream {

	/** Creates a stream.
	 *
	 * @param out */
	public B_OutputStream(final OutputStream out) {

		super(out, -1);
	}
}
