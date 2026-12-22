package ru.myx.ae3.transfer.encoding.stream;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import ru.myx.util.Base64;

/** An output stream that writes what it is given as base64 text (RFC 4648) with line breaks
 * (RFC 2045), on top of another output stream.
 * <p>
 * Three bytes make four characters, so up to two bytes wait in the stream until more come.
 * Flushing writes them with padding, so flush at the end of the data only. Encoding runs in
 * windows through {@link ru.myx.util.Base64#encodeBlock}.
 *
 * @author myx */
public class Base64OutputStream extends FilterOutputStream {

	/** Characters in an encoded line when none is given. */
	public static final int DEFAULT_LINE_LENGTH = 76;

	private static final int WINDOW_BYTES = 3 * 1024;

	private final int lineLength;

	private final byte[] buffer = new byte[3];

	private final byte[] window = new byte[Base64OutputStream.WINDOW_BYTES / 3 * 4];

	private int bufferSize;

	private int lineCount;

	private int totalCount;

	/** Creates a stream with lines of {@link #DEFAULT_LINE_LENGTH} characters.
	 *
	 * @param out */
	public Base64OutputStream(final OutputStream out) {

		this(out, Base64OutputStream.DEFAULT_LINE_LENGTH);
	}

	/** Creates a stream.
	 *
	 * @param out
	 * @param lineLength
	 *            Characters in a line, zero or less for no line breaks. */
	public Base64OutputStream(final OutputStream out, final int lineLength) {

		super(out);
		this.lineLength = lineLength;
	}

	/** Flushes, then closes this stream and the one under it.
	 *
	 * @throws IOException
	 *            If reading or writing fails. */
	@Override
	public void close() throws IOException {

		this.flush();
		super.close();
	}

	/** Encodes source[start..end) in windows, breaking lines where they are full.
	 *
	 * @param source
	 * @param start
	 * @param end
	 * @throws IOException
	 *            If reading or writing fails. */
	private void encodeRun(final byte[] source, final int start, final int end) throws IOException {

		for (int position = start; position < end;) {
			if (this.lineLength > 0 && this.lineCount + 4 > this.lineLength) {
				this.out.write('\r');
				this.out.write('\n');
				this.lineCount = 0;
			}
			final long room = this.lineLength > 0
				? Math.max(1, (this.lineLength - this.lineCount) / 4)
				: Base64OutputStream.WINDOW_BYTES;
			final int stop = position + (int) Math.min(Math.min(room * 3, Base64OutputStream.WINDOW_BYTES), end - position);
			final int written = Base64.encodeBlock(source, position, stop, this.window, 0);
			this.out.write(this.window, 0, written);
			this.lineCount += written;
			this.totalCount += written;
			position = stop;
		}
	}

	/** Writes the bytes that wait for a group of three, with padding.
	 *
	 * @throws IOException
	 *            If reading or writing fails. */
	@Override
	public void flush() throws IOException {

		if (this.bufferSize > 0) {
			this.encodeRun(this.buffer, 0, this.bufferSize);
			this.bufferSize = 0;
		}
	}

	/** Returns the number of encoded characters written so far. Line breaks and the bytes still
	 * waiting are not counted.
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

		int position = startAt;
		final int end = startAt + length;
		if (this.bufferSize > 0) {
			while (position < end && this.bufferSize < 3) {
				this.buffer[this.bufferSize++] = in[position++];
			}
			if (this.bufferSize < 3) {
				return;
			}
			this.encodeRun(this.buffer, 0, 3);
			this.bufferSize = 0;
		}
		final int whole = position + (end - position) / 3 * 3;
		if (whole > position) {
			this.encodeRun(in, position, whole);
		}
		for (position = whole; position < end; ++position) {
			this.buffer[this.bufferSize++] = in[position];
		}
	}

	/** Encodes one byte.
	 *
	 * @param b
	 * @throws IOException
	 *            If reading or writing fails. */
	@Override
	public void write(final int b) throws IOException {

		this.buffer[this.bufferSize] = (byte) b;
		if (++this.bufferSize > 2) {
			this.encodeRun(this.buffer, 0, 3);
			this.bufferSize = 0;
		}
	}
}
