package ru.myx.ae3.transfer.encoding.stream;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** An output stream that writes what it is given as quoted-printable text (RFC 2045 section 6.7),
 * on top of another output stream.
 * <p>
 * Line breaks become CRLF, bytes outside the printable range and the equals sign become escapes,
 * lines are cut with soft line breaks. A blank is held back until the next byte shows whether a line
 * ends, and is escaped then. A blank that is the last byte written is not written out.
 *
 * @author myx */
public class QuotedPrintableOutputStream extends FilterOutputStream {

	/** Characters in an encoded line when none is given. */
	public static final int DEFAULT_LINE_LENGTH = 76;

	private static final byte[] XLAT = "0123456789ABCDEF".getBytes(StandardCharsets.US_ASCII);

	private static final int CHUNK = 256;

	private final int lineLength;

	private final byte[] window = new byte[QuotedPrintableOutputStream.CHUNK * 12 + 16];

	private int lineCount;

	private int lastChar = -1;

	private int totalCount;

	/** Creates a stream with lines of {@link #DEFAULT_LINE_LENGTH} characters.
	 *
	 * @param out */
	public QuotedPrintableOutputStream(final OutputStream out) {

		this(out, QuotedPrintableOutputStream.DEFAULT_LINE_LENGTH);
	}

	/** Creates a stream.
	 *
	 * @param out
	 * @param lineLength
	 *            Characters in a line, a soft line break included, zero or less for no soft line breaks. */
	public QuotedPrintableOutputStream(final OutputStream out, final int lineLength) {

		super(out);
		this.lineLength = lineLength - 1;
	}

	/** Writes a soft line break into the window when the next item would not fit the line.
	 *
	 * @param size
	 *            Characters of the next item.
	 * @param position
	 *            Where to write in the window.
	 * @return position in the window after what was written */
	private int checkLineLength(final int size, int position) {

		if (this.lineLength > 0 && this.lineCount + size > this.lineLength) {
			this.window[position++] = '=';
			this.window[position++] = '\r';
			this.window[position++] = '\n';
			this.lineCount = 0;
		}
		this.lineCount += size;
		return position;
	}

	/** Encodes one byte into the window.
	 *
	 * @param value
	 * @param position
	 *            Where to write in the window, which has room for twelve bytes.
	 * @return position in the window after what was written */
	private int encode(final int value, int position) {

		final int b = value & 0xFF;
		final byte[] target = this.window;
		if (this.lastChar == ' ') {
			if (b == '\r' || b == '\n') {
				position = this.checkLineLength(3, position);
				target[position++] = '=';
				target[position++] = '2';
				target[position++] = '0';
				this.totalCount += 3;
			} else {
				position = this.checkLineLength(1, position);
				target[position++] = ' ';
				this.totalCount += 1;
			}
		}
		final int previous = this.lastChar;
		this.lastChar = b;
		if (b == ' ') {
			return position;
		}
		if (b == '\r') {
			target[position++] = '\r';
			target[position++] = '\n';
			this.lineCount = 0;
		} else if (b == '\n') {
			if (previous != '\r') {
				target[position++] = '\r';
				target[position++] = '\n';
				this.lineCount = 0;
			}
		} else if (b < 0x20 || b > 0x7E || b == 0x3D) {
			position = this.checkLineLength(3, position);
			target[position++] = '=';
			target[position++] = QuotedPrintableOutputStream.XLAT[(b & 0xF0) >> 4];
			target[position++] = QuotedPrintableOutputStream.XLAT[b & 0xF];
			this.totalCount += 3;
		} else {
			position = this.checkLineLength(1, position);
			target[position++] = (byte) b;
			this.totalCount += 1;
		}
		return position;
	}

	/** Returns the number of encoded characters written so far, line breaks not counted.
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
			final int stop = Math.min(end, position + QuotedPrintableOutputStream.CHUNK);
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
