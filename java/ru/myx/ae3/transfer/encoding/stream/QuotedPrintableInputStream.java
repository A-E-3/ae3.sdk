package ru.myx.ae3.transfer.encoding.stream;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** An input stream that reads quoted-printable text (RFC 2045 section 6.7) and gives the bytes it
 * stands for, on top of another input stream. Soft line breaks are removed and blanks before a line
 * end are dropped. Only upper case hex digits are recognised. It reads ahead from the stream under
 * it, up to 4096 bytes, so that stream should end where the data ends.
 *
 * @author myx */
public class QuotedPrintableInputStream extends FilterInputStream {

	private static final byte[] MATRIX = new byte[256];

	static {
		final byte[] digits = "0123456789ABCDEF".getBytes(StandardCharsets.US_ASCII);
		for (int i = 0; i < digits.length; ++i) {
			QuotedPrintableInputStream.MATRIX[digits[i]] = (byte) i;
		}
	}

	private final byte[] raw = new byte[4096];

	private int rawIndex;

	private int rawSize;

	private boolean finished;

	private int validBlanks;

	private int bufferByte = -1;

	/** Creates a stream.
	 *
	 * @param in */
	public QuotedPrintableInputStream(final InputStream in) {

		super(in);
	}

	/** Not supported.
	 *
	 * @throws IOException
	 *            Always. */
	@Override
	public int available() throws IOException {

		throw new IOException("Method not suported: available()");
	}

	/** Returns the next byte of the stream under this one, 0 to 255, or -1 at its end, from a buffer
	 * filled by reads of up to 4096 bytes.
	 *
	 * @return byte value or -1
	 * @throws IOException
	 *            If reading or writing fails. */
	private int input() throws IOException {

		while (this.rawIndex >= this.rawSize) {
			if (this.finished) {
				return -1;
			}
			final int count = this.in.read(this.raw);
			if (count == -1) {
				this.finished = true;
				return -1;
			}
			this.rawSize = count;
			this.rawIndex = 0;
		}
		return this.raw[this.rawIndex++] & 0xFF;
	}

	/** Does nothing, marking is not supported. */
	public void mark() {
		// empty
	}

	/** Does nothing, marking is not supported.
	 *
	 * @param readLimit */
	@Override
	public void mark(final int readLimit) {
		// empty
	}

	/** Tells that marking is not supported.
	 *
	 * @return false */
	@Override
	public boolean markSupported() {

		return false;
	}

	/** Reads one decoded byte.
	 *
	 * @return byte value, or -1 at the end
	 * @throws IOException
	 *            If reading or writing fails. */
	@Override
	public int read() throws IOException {

		for (;;) {
			if (this.validBlanks > 0) {
				this.validBlanks--;
				return ' ';
			}
			int a = 0;
			if (this.bufferByte != -1) {
				a = this.bufferByte;
				this.bufferByte = -1;
			} else {
				a = this.input();
			}
			if (a == ' ') {
				while ((a = this.input()) == ' ') {
					this.validBlanks++;
				}
				if (a == '\n' || a == '\r' || a == -1) {
					this.validBlanks = 0;
				} else {
					this.bufferByte = a;
					a = ' ';
				}
				return a;
			}
			if (a != '=') {
				return a;
			}
			final int b = this.input();
			if (b == '\n') {
				continue;
			}
			if (b == -1) {
				return -1;
			}
			if (b == '\r') {
				final int c = this.input();
				if (c != '\n') {
					this.bufferByte = c;
				}
				continue;
			}
			final int c = this.input();
			return QuotedPrintableInputStream.MATRIX[b] << 4 & 0xF0 | QuotedPrintableInputStream.MATRIX[c] & 0xF;
		}
	}

	/** Reads into a whole array.
	 *
	 * @param out
	 * @return number of bytes read, or -1 at the end
	 * @throws IOException
	 *            If reading or writing fails. */
	@Override
	public int read(final byte[] out) throws IOException {

		return this.read(out, 0, out.length);
	}

	/** Reads into a part of an array, until it is full or the data ends.
	 *
	 * @param out
	 * @param startAt
	 * @param length
	 * @return number of bytes read, or -1 at the end
	 * @throws IOException
	 *            If reading or writing fails. */
	@Override
	public int read(final byte[] out, final int startAt, final int length) throws IOException {

		int answer = 0;
		for (int i = 0; i < length; ++i) {
			final int tmp = this.read();
			if (tmp == -1) {
				if (i == 0) {
					answer = -1;
				}
				break;
			}
			out[startAt + i] = (byte) tmp;
			answer++;
		}
		return answer;
	}

	/** Marking is not supported.
	 *
	 * @throws IOException
	 *             Always. */
	@Override
	public void reset() throws IOException {

		throw new IOException("Method not suported: reset()");
	}

	/** Not supported.
	 *
	 * @param skip
	 * @return nothing
	 * @throws IOException
	 *            Always. */
	@Override
	public long skip(final long skip) throws IOException {

		throw new IOException("Method not suported: skip()");
	}
}
