package ru.myx.ae3.transfer.encoding.stream;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/** An output stream that writes message data for the SMTP DATA command (RFC 5321 section 4.5.2),
 * on top of another output stream: every line break becomes CRLF and a dot at the start of a line is
 * doubled. The first byte counts as the start of a line.
 *
 * @author myx */
public class SmtpOutputStream extends FilterOutputStream {

	private static final int CHUNK = 512;

	private final byte[] window = new byte[SmtpOutputStream.CHUNK * 2];

	private int lastChar = '\n';

	/** Creates a stream.
	 *
	 * @param out */
	public SmtpOutputStream(final OutputStream out) {

		super(out);
	}

	/** Encodes one byte into the window.
	 *
	 * @param b
	 * @param position
	 *            Where to write in the window, which has room for two bytes.
	 * @return position in the window after what was written */
	private int encode(final int b, int position) {

		final byte[] target = this.window;
		if (b == '\r') {
			target[position++] = '\r';
			target[position++] = '\n';
		} else if (b == '\n') {
			if (this.lastChar != '\r') {
				target[position++] = '\r';
				target[position++] = '\n';
			}
		} else if (b == '.' && (this.lastChar == '\r' || this.lastChar == '\n')) {
			target[position++] = '.';
			target[position++] = '.';
		} else {
			target[position++] = (byte) b;
		}
		this.lastChar = b;
		return position;
	}

	/** Writes a whole array.
	 *
	 * @param b
	 * @throws IOException
	 *            If reading or writing fails. */
	@Override
	public void write(final byte[] b) throws IOException {

		this.write(b, 0, b.length);
	}

	/** Writes a part of an array.
	 *
	 * @param b
	 * @param startAt
	 * @param length
	 * @throws IOException
	 *            If reading or writing fails. */
	@Override
	public void write(final byte[] b, final int startAt, final int length) throws IOException {

		final int end = startAt + length;
		for (int position = startAt; position < end;) {
			final int stop = Math.min(end, position + SmtpOutputStream.CHUNK);
			int target = 0;
			for (; position < stop; ++position) {
				target = this.encode(b[position], target);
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

		this.out.write(this.window, 0, this.encode(b, 0));
	}

	/** Tells whether the next byte starts a line: nothing was written yet, or the last byte ended a
	 * line.
	 *
	 * @return true at the start of a line */
	public boolean isLineStart() {

		return this.lastChar == '\r' || this.lastChar == '\n';
	}

	/** Writes a single dot, with no doubling: the first character of the line that ends the data.
	 *
	 * @throws IOException
	 *            If reading or writing fails. */
	public void writeDot() throws IOException {

		this.out.write('.');
	}

	/** Writes CRLF.
	 *
	 * @throws IOException
	 *            If reading or writing fails. */
	public void writeln() throws IOException {

		this.out.write('\r');
		this.out.write('\n');
	}
}
