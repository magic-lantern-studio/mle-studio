package com.wizzer.mle.studio.dwp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import com.wizzer.mle.studio.dwp.domain.DwpTable;

/**
 * Reads workprints through the two table methods of DwpReader, which are
 * protected, so this is in its package.
 */
final class TableSupport
{
	static
	{
		System.loadLibrary("DwpReader");
	}

	private static final AtomicInteger s_count = new AtomicInteger();

	private TableSupport()
	{}

	static String workprint(String items)
	{
		return "#DWP 1.0 ascii\n" + items + "\n";
	}

	/**
	 * The native method itself. DwpReader.read() also prints the workprint,
	 * and takes time quadratic in its size to do so (finding F12 of the test
	 * plan).
	 */
	static DwpTable byData(byte[] data)
	{
		return new DwpReader(data).buildTableFromNativeData(data);
	}

	static DwpTable byFile(String filename)
	{
		return new DwpReader(filename).read();
	}

	static String describe(DwpTable table)
	{
		return table == null ? "null" : table.describe();
	}

	/**
	 * As describe(), without what an Include brought in. A file's includes are
	 * found next to it; the includes of bytes have no such place.
	 */
	static String describeWithoutIncluded(DwpTable table)
	{
		StringBuilder text = new StringBuilder();
		int skipBelow = -1;
		for (String line : describe(table).split("\n"))
		{
			int depth = (line.length() - line.stripLeading().length()) / 2;
			if (skipBelow >= 0 && depth > skipBelow)
				continue;
			skipBelow = line.stripLeading().startsWith("DwpIncludeAttribute") ? depth : -1;
			text.append(line).append('\n');
		}
		return text.toString();
	}

	/**
	 * Read a workprint from a file and from its bytes, and check that the two
	 * tables are the same.
	 *
	 * @return The table as text.
	 */
	static String describeBothWays(Path dir, String contents) throws IOException
	{
		Path file = dir.resolve("t" + s_count.incrementAndGet() + ".dwp");
		Files.writeString(file, contents);
		String fromFile = describe(byFile(file.toString()));
		String fromData = describe(byData(contents.getBytes(StandardCharsets.UTF_8)));
		assertEquals(fromFile, fromData, "by file and by bytes");
		return fromFile;
	}
}
