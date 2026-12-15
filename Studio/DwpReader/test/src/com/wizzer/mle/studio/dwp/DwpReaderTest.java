package com.wizzer.mle.studio.dwp;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.wizzer.mle.studio.dwp.attribute.DwpSetAttribute;
import com.wizzer.mle.studio.dwp.domain.DwpTable;

/**
 * Tests of the native DwpReader library. It is in DwpReader's package to reach
 * the protected native methods.
 *
 * CTest runs each test in its own Java virtual machine, so that a crash in the
 * library fails only that test.
 */
public class DwpReaderTest
{
	private static final String WORKPRINT = "#DWP 1.0 ascii\n( Set set0 MlSet )\n";

	static
	{
		System.loadLibrary("DwpReader");
	}

	@TempDir
	Path m_dir;

	private String write(String name, String contents) throws IOException
	{
		return Files.writeString(m_dir.resolve(name), contents).toString();
	}

	private static byte[] readToBytes(String filename)
	{
		return new DwpReader(filename).buildArrayFromNativeDwp(filename);
	}

	private static void assertHoldsSet0(DwpTable table)
	{
		assertNotNull(table);
		var items = table.getDwpElements().getChildren();
		assertEquals(1, items.size());
		DwpSetAttribute set = assertInstanceOf(DwpSetAttribute.class, items.get(0));
		assertEquals("set0", set.name);
		assertEquals("MlSet", set.type);
	}

	// B1: the library loads and all three native methods are found.
	@Test
	void loadsAndFindsAllThreeMethods() throws IOException
	{
		String file = write("a.dwp", WORKPRINT);
		assertNotNull(readToBytes(file));
		assertHoldsSet0(new DwpReader(file).read());
		assertHoldsSet0(new DwpReader(WORKPRINT.getBytes(StandardCharsets.US_ASCII)).read());
	}

	// A1: a valid ASCII workprint reads to bytes that hold its items.
	@Test
	void readsAWorkprintToBytes() throws IOException
	{
		byte[] bytes = readToBytes(write("a.dwp", WORKPRINT));
		assertNotNull(bytes);
		assertTrue(new String(bytes, StandardCharsets.US_ASCII).contains("( Set set0 MlSet )"));
	}

	// A1, finding F10: the bytes read back to the same items, and writing
	// them again gives the same bytes.
	@Test
	void theBytesReadBackToTheSameItems() throws IOException
	{
		byte[] bytes = readToBytes(write("a.dwp", WORKPRINT));
		String copy = Files.write(m_dir.resolve("b.dwp"), bytes).toString();

		assertHoldsSet0(new DwpReader(copy).read());
		assertArrayEquals(bytes, readToBytes(copy));
	}

	private static String text(byte[] bytes)
	{
		assertNotNull(bytes);
		return new String(bytes, StandardCharsets.US_ASCII);
	}

	// A2, finding F1: each file read gives its own contents.
	@Test
	void eachFileGivesItsOwnContents() throws IOException
	{
		for (int i = 0; i < 200; i++)
		{
			String mark = String.format("mark%03d", i);
			String file = write(String.format("f%03d.dwp", i), "#DWP 1.0 ascii\n( Set " + mark + " MlSet )\n");
			String contents = text(readToBytes(file));
			assertTrue(contents.contains(mark), file + " gave " + contents);
		}
	}

	// A3, finding F7: a changed file is read again.
	@Test
	void aChangedFileIsReadAgain() throws IOException
	{
		String file = write("a.dwp", WORKPRINT);
		assertTrue(text(readToBytes(file)).contains("set0"));

		write("a.dwp", "#DWP 1.0 ascii\n( Set set1 MlSet )\n");
		assertTrue(text(readToBytes(file)).contains("set1"));
	}

	// E1, finding F2: null gives null, and the virtual machine survives.
	@Test
	void nullGivesNull()
	{
		DwpReader reader = new DwpReader((String) null);
		assertNull(reader.buildArrayFromNativeDwp(null));
		assertNull(reader.buildTableFromNativeDwp(null));
		assertNull(reader.buildTableFromNativeData(null));
	}

	private static void assertIsRead(Path file) throws IOException
	{
		String name = Files.writeString(file, WORKPRINT).toString();
		assertTrue(text(readToBytes(name)).contains("set0"), name);
		assertHoldsSet0(new DwpReader(name).read());
	}

	// E4, finding F3: non-ASCII names, inside and outside the basic
	// multilingual plane, are read.
	@Test
	void anyFilenameIsRead() throws IOException
	{
		assertIsRead(m_dir.resolve("caf\u00e9-\u65e5\u672c.dwp"));
		assertIsRead(m_dir.resolve("clapper-\ud83c\udfac.dwp"));
	}

	// E4, finding F11: a long path is read. CTest does not run this until
	// mle-core-util is fixed: it now ends the virtual machine.
	@Test
	void aLongPathIsRead() throws IOException
	{
		Path deep = Files.createDirectories(m_dir.resolve("d".repeat(200)).resolve("d".repeat(200)));
		assertIsRead(deep.resolve("a.dwp"));
	}

	// E6, finding F2: dump() on a reader made from bytes.
	@Test
	void dumpOfAReaderMadeFromBytesIsRefused()
	{
		assertFalse(new DwpReader(WORKPRINT.getBytes(StandardCharsets.US_ASCII)).dump());
	}

	// T7, finding F4: data that ends with the last byte of an item.
	@Test
	void dataEndingWithAnItemIsReadAndLeftUnchanged()
	{
		byte[] data = WORKPRINT.strip().getBytes(StandardCharsets.US_ASCII);
		byte[] before = data.clone();

		assertHoldsSet0(new DwpReader(data).read());
		assertArrayEquals(before, data);
	}

	// E2: a bad file gives null, and a good read still works afterwards.
	private void assertRejected(String filename) throws IOException
	{
		assertNull(readToBytes(filename));
		assertNull(new DwpReader(filename).read());

		String good = write("good.dwp", WORKPRINT);
		assertNotNull(readToBytes(good));
		assertHoldsSet0(new DwpReader(good).read());
	}

	@Test
	void aMissingFileGivesNull() throws IOException
	{
		assertRejected(m_dir.resolve("none.dwp").toString());
	}

	@Test
	void anEmptyFileGivesNull() throws IOException
	{
		assertRejected(write("empty.dwp", ""));
	}

	@Test
	void aFileThatIsNotAWorkprintGivesNull() throws IOException
	{
		assertRejected(write("text.dwp", "not a workprint\n"));
	}

	@Test
	void anUnreadableFileGivesNull() throws IOException
	{
		Path file = Path.of(write("locked.dwp", WORKPRINT));
		assertTrue(file.toFile().setReadable(false, false));
		// A superuser can read it anyway.
		assumeFalse(Files.isReadable(file));
		assertRejected(file.toString());
	}
}
