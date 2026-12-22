package ru.myx.ae3.transfer.encoding.stream;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/** An output stream that writes what it is given as 7bit text, on top of another output stream: the
 * high bit of each byte is dropped, and the special characters of RFC 5322 may be quoted with a
 * backslash.
 *
 * @author myx */
public class Bit7OutputStream extends FilterOutputStream {

	private static final int CHUNK = 512;

	/** Tells whether a character is one of {@code ()<>@,;:.[]"'\}.
	 *
	 * @param ch
	 * @return true for a special character */
	protected static final boolean isSpecial(final int ch) {

		switch (ch) {
			case '(' :
			case ')' :
			case '<' :
			case '>' :
			case '@' :
			case ',' :
			case ';' :
			case ':' :
			case '.' :
			case '[' :
			case ']' :
			case '\"' :
			case '\'' :
			case '\\' :
				return true;
			default :
				return false;
		}
	}

	private final boolean quoteSpecials;

	private final byte[] window = new byte[Bit7OutputStream.CHUNK * 2];

	/** Creates a stream.
	 *
	 * @param out
	 * @param quoteSpecials
	 *            True to put a backslash before each special character. */
	public Bit7OutputStream(final OutputStream out, final boolean quoteSpecials) {

		super(out);
		this.quoteSpecials = quoteSpecials;
	}

	/** Writes a whole array.
	 *
	 * @param in
	 * @throws IOException
	 *            If reading or writing fails. */
	@Override
	public void write(final byte[] in) throws IOException {

		this.write(in, 0, in.length);
	}

	/** Writes a part of an array.
	 *
	 * @param in
	 * @param startAt
	 * @param length
	 * @throws IOException
	 *            If reading or writing fails. */
	@Override
	public void write(final byte[] in, final int startAt, final int length) throws IOException {

		final int end = startAt + length;
		for (int position = startAt; position < end;) {
			final int stop = Math.min(end, position + Bit7OutputStream.CHUNK);
			int target = 0;
			for (; position < stop; ++position) {
				final int o = in[position] & 0x7F;
				if (this.quoteSpecials && Bit7OutputStream.isSpecial(o)) {
					this.window[target++] = '\\';
				}
				this.window[target++] = (byte) o;
			}
			this.out.write(this.window, 0, target);
		}
	}

	/** Writes one byte.
	 *
	 * @param b
	 * @throws IOException
	 *            If reading or writing fails. */
	@Override
	public void write(final int b) throws IOException {

		final int o = b & 0x7F;
		if (this.quoteSpecials && Bit7OutputStream.isSpecial(o)) {
			this.out.write('\\');
		}
		this.out.write(o);
	}
}
