package com.wizzer.mle.studio.dwp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.wizzer.mle.studio.dwp.domain.DwpTable;

/** Tests of the reader with damaged input, many threads and many reads. */
public class DwpRobustnessTest
{
	@TempDir
	Path m_dir;

	private static final Path WORKPRINTS = Path.of(System.getProperty("workprints.dir"));

	static
	{
		System.loadLibrary("DwpReader");
	}

	/** The resident size of this process, in kilobytes. */
	private static long residentKb() throws IOException
	{
		for (String line : Files.readAllLines(Path.of("/proc/self/status")))
			if (line.startsWith("VmRSS:"))
				return Long.parseLong(line.replaceAll("\\D", ""));
		throw new IllegalStateException("no VmRSS");
	}

	// E3: a workprint cut off anywhere, by file and by bytes.
	@Test
	void aTruncatedWorkprintDoesNotCrash() throws IOException
	{
		byte[] whole = Files.readAllBytes(WORKPRINTS.resolve("corpus/mle-titles_mtea.dwp"));
		int step = Math.max(1, whole.length / 200);
		int count = 0;
		for (int length = 0; length < whole.length; length += step)
		{
			byte[] part = java.util.Arrays.copyOf(whole, length);
			Path file = m_dir.resolve("cut.dwp");
			Files.write(file, part);
			TableSupport.byData(part);
			TableSupport.byFile(file.toString());
			count++;
		}
		assertTrue(count >= 100);
	}

	// E3: bytes that are not text, and text that is not a workprint.
	@Test
	void noiseDoesNotCrash() throws IOException
	{
		Random random = new Random(20261215);
		for (int i = 0; i < 300; i++)
		{
			byte[] noise = new byte[random.nextInt(2000)];
			random.nextBytes(noise);
			if (i % 3 == 1)	// Start like a workprint.
				noise = ("#DWP 1.0 ascii\n( " + new String(noise, StandardCharsets.ISO_8859_1)).getBytes(StandardCharsets.ISO_8859_1);
			Path file = m_dir.resolve("noise.dwp");
			Files.write(file, noise);
			TableSupport.byData(noise);
			TableSupport.byFile(file.toString());
		}
	}

	// E3: brackets that are not matched, and items that are not closed.
	@Test
	void unbalancedItemsDoNotCrash() throws IOException
	{
		for (String text : new String[] {
			"(", ")", "( )", "( ( ( (", ") ) ) )", "( Set", "( Set s1", "( Set s1 MySet",
			"( Property p int", "( Property p int 1", "( Property p IntArray [ 1, 2",
			"( Property p IntArray [", "( Property p string \"never closed", "( Property p MlTransform 1 2 3",
			"( Group g MyGroup ( Set s1 MySet )" })
		{
			byte[] data = TableSupport.workprint(text).getBytes(StandardCharsets.UTF_8);
			Path file = m_dir.resolve("open.dwp");
			Files.write(file, data);
			TableSupport.byData(data);
			TableSupport.byFile(file.toString());
		}
	}

	// E5: an Include of a file that is not there.
	@Test
	void aMissingIncludeIsReportedAndTheRestIsRead() throws IOException
	{
		String table = TableSupport.describeBothWays(m_dir, TableSupport.workprint(
			"( Include missing.wpf )\n( Set s1 MySet )"));

		assertEquals("DwpIncludeAttribute[missing.wpf, false]\nDwpSetAttribute[s1, MySet, false]\n", table);
	}

	// E5: a file that includes itself, and two that include each other.
	@Test
	void filesThatIncludeEachOtherDoNotLoopForever() throws IOException
	{
		Path self = m_dir.resolve("self.dwp");
		Files.writeString(self, TableSupport.workprint("( Include self.dwp )\n( Set s1 MySet )"));
		Path a = m_dir.resolve("a.dwp"), b = m_dir.resolve("b.dwp");
		Files.writeString(a, TableSupport.workprint("( Include b.dwp )\n( Set sa MySet )"));
		Files.writeString(b, TableSupport.workprint("( Include a.dwp )\n( Set sb MySet )"));

		for (Path file : new Path[] { self, a })
			assertTimeoutPreemptively(Duration.ofSeconds(30), () -> {
				TableSupport.byFile(file.toString());
			}, file.toString());
	}

	// E7: reads of different files from several threads at once.
	@Test
	void readsFromSeveralThreadsGiveTheSameTables() throws Exception
	{
		List<Path> files = new ArrayList<>();
		for (int i = 0; i < 12; i++)
		{
			Path file = m_dir.resolve("w" + i + ".dwp");
			Files.writeString(file, TableSupport.workprint(IntStream.range(0, 20 + i)
				.mapToObj(k -> "( Set s" + k + " Type" + k + " )").collect(Collectors.joining("\n"))));
			files.add(file);
		}
		List<String> expected = new ArrayList<>();
		for (Path file : files)
			expected.add(TableSupport.describe(TableSupport.byFile(file.toString())));

		ExecutorService pool = Executors.newFixedThreadPool(8);
		try
		{
			List<Future<String>> results = new ArrayList<>();
			for (int round = 0; round < 40; round++)
				for (int i = 0; i < files.size(); i++)
				{
					int which = i;
					Callable<String> read = () -> which + ":" + TableSupport.describe(TableSupport.byFile(files.get(which).toString()));
					results.add(pool.submit(read));
					Callable<String> readBytes = () -> which + ":" + TableSupport.describe(
						TableSupport.byData(Files.readAllBytes(files.get(which))));
					results.add(pool.submit(readBytes));
				}
			for (Future<String> result : results)
			{
				String got = result.get();
				int which = Integer.parseInt(got.substring(0, got.indexOf(':')));
				assertEquals(expected.get(which), got.substring(got.indexOf(':') + 1));
			}
		}
		finally
		{
			pool.shutdownNow();
		}
	}

	// F8: a workprint with very many items, so very many local references.
	@Test
	void aWorkprintWithManyItemsIsRead() throws IOException
	{
		int items = 200000;
		String text = TableSupport.workprint(IntStream.range(0, items)
			.mapToObj(k -> "( Set s" + k + " MySet ( Property x int " + k + " ) )").collect(Collectors.joining("\n")));
		DwpTable table = TableSupport.byData(text.getBytes(StandardCharsets.UTF_8));

		assertNotNull(table);
		assertEquals(items, table.getDwpElements().getChildren().size());
	}

	// F12: read() on bytes prints the workprint first, and used to take time
	// quadratic in its size to make the text.
	@Test
	void readOnBytesOfALargeWorkprintIsQuick() throws IOException
	{
		int length = 50000;
		String numbers = IntStream.range(0, length).mapToObj(Integer::toString).collect(Collectors.joining(", "));
		byte[] data = TableSupport.workprint("( Property i IntArray [ " + numbers + " ] )\n( Property f FloatArray [ " + numbers + " ] )")
			.getBytes(StandardCharsets.UTF_8);

		DwpTable table = assertTimeoutPreemptively(Duration.ofSeconds(10), () -> new DwpReader(data).read());

		assertEquals(2, table.getDwpElements().getChildren().size());
	}

	// M1 (F5, F6): the same workprint read many times; memory use levels off.
	@Test
	void manyReadsDoNotGrowMemoryByFile() throws IOException
	{
		Path file = WORKPRINTS.resolve("corpus/mle-titles_mtea.dwp");
		assertLevelsOff(() -> TableSupport.byFile(file.toString()));
	}

	@Test
	void manyReadsDoNotGrowMemoryByBytes() throws IOException
	{
		byte[] data = Files.readAllBytes(WORKPRINTS.resolve("corpus/mle-titles_mtea.dwp"));
		assertLevelsOff(() -> TableSupport.byData(data));
	}

	@Test
	void manyReadsDoNotGrowMemoryToBytes() throws IOException
	{
		String name = WORKPRINTS.resolve("corpus/mle-titles_mtea.dwp").toString();
		DwpReader reader = new DwpReader(name);
		assertLevelsOff(() -> reader.buildArrayFromNativeDwp(name));
	}

	private static void assertLevelsOff(Runnable read) throws IOException
	{
		int perRound = 3000;
		// Warm up: the compiler and the Java heap settle in the first reads,
		// and more slowly on a busy machine.
		for (int i = 0; i < 4 * perRound; i++)
			read.run();
		System.gc();
		long first = residentKb();
		for (int round = 0; round < 4; round++)
			for (int i = 0; i < perRound; i++)
				read.run();
		System.gc();
		long growth = residentKb() - first;

		// 12,000 reads; a leak of even 1 KB a read would add 12 MB.
		assertTrue(growth < 8 * 1024, "resident size grew by " + growth + " KB");
	}
}
