package ru.myx.ae3.transfer.encoding.stream;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

/** An input stream that reads message data of the SMTP DATA command (RFC 5321 section 4.5.2) and
 * gives the message, on top of another input stream: every line break becomes CRLF and a doubled dot
 * at the start of a line becomes one. The first byte counts as the start of a line. It reads ahead
 * from the stream under it, up to 4096 bytes, so that stream should end where the data ends.
 *
 * @author myx */
public class SmtpInputStream extends FilterInputStream {

	private final byte[] raw = new byte[4096];

	private int rawIndex;

	private int rawSize;

	private boolean finished;

	private int pos = 2;

	private byte last = (byte) '\n';

	private boolean haveDot;

	/** Creates a stream.
	 *
	 * @param in */
	public SmtpInputStream(final InputStream in) {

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

	/** Reads one byte of the message.
	 *
	 * @return byte value, or -1 at the end
	 * @throws IOException
	 *            If reading or writing fails. */
	@Override
	public int read() throws IOException {

		for (;;) {
			switch (this.pos) {
				case 0 :
					this.pos = 1;
					return '\r';
				case 1 :
					this.pos = 2;
					return '\n';
				default :
			}
			final int tmp = this.input();
			if (tmp == '\r') {
				this.last = (byte) '\r';
				this.pos = 0;
				continue;
			}
			if (tmp == '\n') {
				if (this.last != '\r') {
					this.last = (byte) '\r';
					this.pos = 0;
				}
				continue;
			}
			if (tmp == '.') {
				if (this.last == '.' && this.haveDot) {
					this.haveDot = false;
					continue;
				}
				this.haveDot = this.last == '\r' || this.last == '\n';
				this.last = (byte) '.';
				return '.';
			}
			this.last = (byte) tmp;
			return tmp;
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
