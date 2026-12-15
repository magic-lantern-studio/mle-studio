package com.wizzer.mle.studio.dwp;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Tests with the workprints of the Magic Lantern projects. */
public class DwpCorpusTest
{
	private static final Path WORKPRINTS = Path.of(System.getProperty("workprints.dir"));

	static
	{
		System.loadLibrary("DwpReader");
	}

	static Stream<Path> workprints() throws IOException
	{
		try (Stream<Path> files = Files.walk(WORKPRINTS))
		{
			return files.filter(p -> p.toString().endsWith(".dwp") || p.toString().endsWith(".wpf"))
				.sorted().toList().stream();
		}
	}

	// The workprints that the golden files are for, as in the tests of
	// mle-core-dwp.
	static Stream<Arguments> goldenFiles()
	{
		return Stream.of(
			Arguments.of("corpus/mle-core-dwp_HelloWorld.dwp", "golden/HelloWorld.dwp"),
			Arguments.of("corpus/mle-studio_TestDWPProperties.dwp", "golden/TestDWPProperties.dwp"),
			Arguments.of("corpus/mle-titles_mtea.dwp", "golden/mtea.dwp"),
			Arguments.of("corpus/mle-core-dpp_test.dwp", "golden/test.dwp"),
			Arguments.of("corpus/mle-parts_MleBr3dSet.wpf", "golden/MleBr3dSet.wpf"));
	}

	// T4: every workprint gives the same table by file and by bytes, read
	// again and again.
	@ParameterizedTest(name = "{0}")
	@MethodSource("workprints")
	void aWorkprintGivesTheSameTableByFileAndByBytes(Path file) throws IOException
	{
		byte[] bytes = Files.readAllBytes(file);
		String first = TableSupport.describe(TableSupport.byFile(file.toString()));

		// A file's includes are found next to it, so only what the Include
		// items themselves bring in differs.
		assertEquals(TableSupport.describeWithoutIncluded(TableSupport.byFile(file.toString())),
			TableSupport.describeWithoutIncluded(TableSupport.byData(bytes)));
		for (int i = 0; i < 5; i++)
			assertEquals(first, TableSupport.describe(TableSupport.byFile(file.toString())));
	}

	// A5: what is written is what the DWP library writes, byte for byte, with
	// no trailing zero.
	@ParameterizedTest(name = "{0}")
	@MethodSource("goldenFiles")
	void theBytesAreTheGoldenFile(String source, String golden) throws IOException
	{
		String name = WORKPRINTS.resolve(source).toString();
		byte[] bytes = new DwpReader(name).buildArrayFromNativeDwp(name);

		assertNotNull(bytes, source);
		assertArrayEquals(Files.readAllBytes(WORKPRINTS.resolve(golden)), bytes, source);
	}

	// Finding F13 of the test plan: MediaTest.dwp has properties without a
	// type. The library writes the text, as its golden file shows, but reports
	// an error, and so no bytes are returned.
	@org.junit.jupiter.api.Test
	void aWorkprintWithAnErrorGivesNoBytes() throws IOException
	{
		String name = WORKPRINTS.resolve("MediaTest.dwp").toString();

		assertNull(new DwpReader(name).buildArrayFromNativeDwp(name));
	}
}
