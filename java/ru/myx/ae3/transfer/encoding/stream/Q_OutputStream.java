package ru.myx.ae3.transfer.encoding.stream;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** An output stream that writes what it is given as the text of a "Q" header word (RFC 2047),
 * on top of another output stream: a blank becomes an underscore, bytes outside the printable range
 * and the special characters become escapes.
 *
 * @author myx */
public class Q_OutputStream extends FilterOutputStream {

	/** Characters in an encoded line when none is given. */
	public static final int DEFAULT_LINE_LENGTH = 76;

	private static final byte[] XLAT = "0123456789ABCDEF".getBytes(StandardCharsets.US_ASCII);

	private static final int CHUNK = 512;

	/** Returns the length of the encoding of bytes.
	 *
	 * @param input
	 * @return number of characters */
	public static int encodedLength(final byte[] input) {

		int count = 0;
		for (final byte element : input) {
			final int ch = element & 0xFF;
			if (ch < 0x20 || ch > 0x7E || Q_OutputStream.isSpecial(ch)) {
				count += 3;
			} else {
				count++;
			}
		}
		return count;
	}

	/** Returns the length of the encoding of text, taking each char as one byte.
	 *
	 * @param input
	 * @return number of characters */
	public static int encodedLength(final char[] input) {

		int count = 0;
		for (final char element : input) {
			final int ch = element & 0xFF;
			if (ch < 0x20 || ch > 0x7E || Q_OutputStream.isSpecial(ch)) {
				count += 3;
			} else {
				count++;
			}
		}
		return count;
	}

	/** Tells whether a character must be written as an escape.
	 *
	 * @param ch
	 * @return true for a special character */
	protected static boolean isSpecial(final int ch) {

		switch (ch) {
			case '=' :
			case '_' :
			case '?' :
			case '(' :
			case ')' :
			case '<' :
			case '>' :
			case '@' :
			case '"' :
			case '\'' :
			case ',' :
			case ';' :
			case ':' :
			case '\\' :
			case '.' :
			case '[' :
			case ']' :
				return true;

			default :
				return false;
		}
	}

	private final byte[] window = new byte[Q_OutputStream.CHUNK * 3];

	private int totalCount;

	/** Creates a stream.
	 *
	 * @param out */
	public Q_OutputStream(final OutputStream out) {

		super(out);
	}

	/** Encodes one byte into the window.
	 *
	 * @param value
	 * @param position
	 *            Where to write in the window, which has room for three bytes.
	 * @return position in the window after what was written */
	private int encode(final int value, int position) {

		final int b = value & 0xFF;
		final byte[] target = this.window;
		if (b == ' ') {
			target[position++] = '_';
			this.totalCount += 1;
		} else if (b < 0x20 || b > 0x7E || Q_OutputStream.isSpecial(b)) {
			target[position++] = '=';
			target[position++] = Q_OutputStream.XLAT[(b & 0xF0) >> 4];
			target[position++] = Q_OutputStream.XLAT[b & 0xF];
			this.totalCount += 3;
		} else {
			target[position++] = (byte) b;
			this.totalCount += 1;
		}
		return position;
	}

	/** Returns the number of encoded characters written so far.
	 *
	 * @return count */
	public int getWrittenLength() {

		return this.totalCount;
	}

	/** Encodes a whole array.
	 *
	 * @param in
	 * @throws IOException
	 *            If reading or writing fails. */
	@Override
	public void write(final byte[] in) throws IOException {

		this.write(in, 0, in.length);
	}

	/** Encodes a part of an array.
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
			final int stop = Math.min(end, position + Q_OutputStream.CHUNK);
			int target = 0;
			for (; position < stop; ++position) {
				target = this.encode(in[position], target);
			}
			this.out.write(this.window, 0, target);
		}
	}

	/** Encodes one byte.
	 *
	 * @param b
	 * @throws IOException
	 *            If reading or writing fails. */
	@Override
	public void write(final int b) throws IOException {

		this.out.write(this.window, 0, this.encode(b, 0));
	}
}
