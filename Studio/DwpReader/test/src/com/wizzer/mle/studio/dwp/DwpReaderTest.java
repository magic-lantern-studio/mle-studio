package com.wizzer.mle.studio.dwp;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
 * CTest runs each test in its own Java virtual machine, because the library
 * keeps a cache of readers for the life of the process.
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

	// A1, finding F10 of the test plan: the bytes do not read back. The items
	// are wrapped in an "Item" that is unknown when read, and they are lost.
	// CTest expects this test to fail until that is fixed.
	@Test
	void theBytesReadBackToTheSameItems() throws IOException
	{
		byte[] bytes = readToBytes(write("a.dwp", WORKPRINT));

		// The much longer name keeps the reader cache from answering with
		// a.dwp (finding F1).
		Path copy = Files.write(m_dir.resolve("b".repeat(200) + ".dwp"), bytes);
		assertHoldsSet0(new DwpReader(copy.toString()).read());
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
