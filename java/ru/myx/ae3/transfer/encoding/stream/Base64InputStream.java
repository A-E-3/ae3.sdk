package ru.myx.ae3.transfer.encoding.stream;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

import ru.myx.util.Base64;

/** An input stream that reads base64 text (RFC 4648) and gives the bytes it stands for, on top of
 * another input stream. Characters outside the alphabet are skipped and the padding character ends
 * the data. It reads ahead from the stream under it, up to 4096 bytes, so that stream should end
 * where the data ends.
 *
 * @author myx */
public class Base64InputStream extends FilterInputStream {

	private final byte[] raw = new byte[4096];

	private final byte[] decoded = new byte[this.raw.length / 4 * 3 + 8];

	private int index;

	private int size;

	private int state;

	private boolean finished;

	/** Creates a stream.
	 *
	 * @param in */
	public Base64InputStream(final InputStream in) {

		super(in);
	}

	/** Not supported.
	 *
	 * @throws IOException
	 *             Always. */
	@Override
	public int available() throws IOException {

		throw new IOException("Method not suported: available()");
	}

	/** Decodes the next block of the stream under this one into the buffer.
	 *
	 * @return false when no more bytes come
	 * @throws IOException
	 *             If reading fails. */
	private boolean fill() throws IOException {

		while (this.index >= this.size) {
			if (this.finished) {
				return false;
			}
			final int read = this.in.read(this.raw);
			final long block = read == -1
				? Base64.decodeBlock(this.raw, 0, 0, this.decoded, 0, this.state, true)
				: Base64.decodeBlock(this.raw, 0, read, this.decoded, 0, this.state, false);
			this.finished = read == -1;
			this.state = (int) (block >>> 32);
			this.size = (int) block;
			this.index = 0;
		}
		return true;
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
	 *             If reading fails. */
	@Override
	public int read() throws IOException {

		return this.fill()
			? this.decoded[this.index++] & 0xFF
			: -1;
	}

	/** Reads into a whole array.
	 *
	 * @param out
	 * @return number of bytes read, or -1 at the end
	 * @throws IOException
	 *             If reading fails. */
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
	 *             If reading fails. */
	@Override
	public int read(final byte[] out, final int startAt, final int length) throws IOException {

		int count = 0;
		while (count < length && this.fill()) {
			final int part = Math.min(length - count, this.size - this.index);
			System.arraycopy(this.decoded, this.index, out, startAt + count, part);
			this.index += part;
			count += part;
		}
		return count == 0 && length > 0
			? -1
			: count;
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
	 *             Always. */
	@Override
	public long skip(final long skip) throws IOException {

		throw new IOException("Method not suported: skip()");
	}
}
