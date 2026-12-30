// COPYRIGHT_BEGIN
//
// The MIT License (MIT)
//
// Copyright (c) 2000-2021 Wizzer Works
//
// Permission is hereby granted, free of charge, to any person obtaining a copy
// of this software and associated documentation files (the "Software"), to deal
// in the Software without restriction, including without limitation the rights
// to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
// copies of the Software, and to permit persons to whom the Software is
// furnished to do so, subject to the following conditions:
// 
// The above copyright notice and this permission notice shall be included in all
// copies or substantial portions of the Software.
// 
// THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
// IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
// FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
// AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
// LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
// OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
// SOFTWARE.
//
// COPYRIGHT_END

// Declare package.

// Declare package.
package com.wizzer.mle.studio.project.metadata;

// Import standard Java classes.
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Calendar;
import java.util.GregorianCalendar;

// Import JUnit classes.
import junit.framework.TestCase;

/**
 * This class is a JUnit test for the <code>JaxbMetaDataMarshaller</code>
 * class, which marshalls the project meta-data with the Jakarta XML Binding
 * (<code>jakarta.xml.bind</code>) API.
 * <p>
 * Unlike <code>JaxbMetaDataMarshallerTest</code>, this test does not use a
 * file. It marshalls to and unmarshalls from memory, and it checks the XML that
 * is written, the values that come back, and how invalid input is reported.
 * </p>
 * <p>
 * Running it needs a Jakarta XML Binding runtime, such as the
 * <code>com.sun.xml.bind.jaxb-osgi</code> bundle, in addition to the
 * <code>jakarta.xml.bind-api</code> bundle.
 * </p>
 * 
 * @author Mark S. Millard
 */
public class JakartaMetaDataMarshallerTest extends TestCase
{
	// The namespace of the project meta-data schema.
	private static final String NAMESPACE = "http://www.wizzerworks.com/MLE/MetaDataSchema";

	// The marshaller under test.
	private JaxbMetaDataMarshaller m_marshaller = null;

	public JakartaMetaDataMarshallerTest(String name)
	{
		super(name);
	}

	/**
	 * @throws java.lang.Exception
	 */
	protected void setUp() throws Exception
	{
		m_marshaller = new JaxbMetaDataMarshaller();
	}

	/**
	 * @throws java.lang.Exception
	 */
	protected void tearDown() throws Exception
	{
		m_marshaller = null;
	}

	/**
	 * Test that the XML written by <code>marshallMetaData</code> is in the
	 * project meta-data namespace and holds the project type and the title.
	 */
	public void testMarshallWritesProjectXml() throws IOException
	{
		String xml = marshall(createMetaData());

		assertTrue(xml.contains("<project xmlns=\"" + NAMESPACE + "\""));
		assertTrue(xml.contains("major_version=\"" + MleTitleMetaData.MAJOR_VERSION + "\""));
		assertTrue(xml.contains("minor_version=\"" + MleTitleMetaData.MINOR_VERSION + "\""));
		assertTrue(xml.contains("<project_type version=\"" + MleTitleMetaData.PROJECT_TYPE_VERSION
			+ "\">" + MleTitleMetaData.PROJECT_TYPE + "</project_type>"));
		assertTrue(xml.contains("<title_data id=\"www.wizzerworks.com.teapot.project\""
			+ " digital_workprint=\"workprints/teapot.dwp\""));
		assertTrue(xml.contains("<type>Java2D</type>"));
		assertTrue(xml.contains("<digital_playprint>gen/teapot.dpp</digital_playprint>"));
	}

	/**
	 * Test that the values written by <code>marshallMetaData</code> are the
	 * values read by <code>unmarshallMetaData</code>.
	 */
	public void testRoundTrip() throws IOException, MetaDataException
	{
		MleTitleMetaData data = createMetaData();
		MleTitleMetaData result = unmarshall(marshall(data));

		assertEquals(data.getMajorVersion(), result.getMajorVersion());
		assertEquals(data.getMinorVersion(), result.getMinorVersion());
		assertEquals(MleTitleMetaData.PROJECT_TYPE, result.getProjectType());
		assertEquals(MleTitleMetaData.PROJECT_TYPE_VERSION, result.getProjectTypeVersion());

		Object[] titles = result.getProjectData();
		assertEquals(1, titles.length);
		MleTitleMetaData.ProjectDataElement title = (MleTitleMetaData.ProjectDataElement) titles[0];
		assertEquals("www.wizzerworks.com.teapot.project", title.getId());
		assertEquals("workprints/teapot.dwp", title.getDwpFile());
		assertEquals("1.0", title.getVersion());

		Object[] targets = title.getMasterTargets();
		assertEquals(2, targets.length);

		MleTitleMetaData.MasterTargetElement java2d = (MleTitleMetaData.MasterTargetElement) targets[0];
		assertEquals("Java2D", java2d.getType());
		assertEquals("www.wizzerworks.com.teapot.java2d", java2d.getId());
		assertEquals("gen/teapot.dpp", java2d.getDigitalPlayprint());
		assertTrue(java2d.isVerbose());
		assertTrue(java2d.isBigEndian());
		assertFalse(java2d.isFixedPoint());
		assertEquals("src/gen", java2d.getDestinationDirectroy());
		assertEquals("java", java2d.getCodeGeneration());
		assertEquals("gen", java2d.getHeaderPackage());
		assertEquals("ActorID.java", java2d.getActorIdFile());
		assertEquals("GroupID.java", java2d.getGroupIdFile());
		assertEquals("SceneID.java", java2d.getSceneIdFile());
		assertEquals("MediaBom.txt", java2d.getBomFile());
		assertEquals("playprint.py", java2d.getScriptFile());
		assertEquals("DppTOC", java2d.getTocName());
		assertEquals("src/gen", java2d.getSourceDirectory());
		assertEquals("src/gen/playprint.py", java2d.getScriptPath());

		MleTitleMetaData.MasterTargetElement brender = (MleTitleMetaData.MasterTargetElement) targets[1];
		assertEquals("BRender", brender.getType());
		assertEquals("www.wizzerworks.com.teapot.brender", brender.getId());
		assertFalse(brender.isVerbose());
		assertFalse(brender.isBigEndian());
		assertTrue(brender.isFixedPoint());
		assertEquals("c++", brender.getCodeGeneration());
	}

	/**
	 * Test that the tags of a mastering target are written and read in order.
	 */
	public void testTagsRoundTrip() throws IOException, MetaDataException
	{
		String xml = marshall(createMetaData());
		assertTrue(xml.indexOf("<tags>rehearsal</tags>") < xml.indexOf("<tags>debug</tags>"));

		MleTitleMetaData result = unmarshall(xml);
		MleTitleMetaData.ProjectDataElement title = (MleTitleMetaData.ProjectDataElement) result.getProjectData()[0];
		MleTitleMetaData.MasterTargetElement java2d = (MleTitleMetaData.MasterTargetElement) title.getMasterTargets()[0];

		assertNotNull(java2d.getTags());
		assertEquals(Arrays.asList("rehearsal", "debug"), java2d.getTags());
	}

	/**
	 * Test that a mastering tool that the target does not use is not written,
	 * and is not selected when it is read back.
	 */
	public void testUnselectedToolsRoundTrip() throws IOException, MetaDataException
	{
		MleTitleMetaData data = createMetaData();
		MleTitleMetaData.ProjectDataElement title = (MleTitleMetaData.ProjectDataElement) data.getProjectData()[0];
		MleTitleMetaData.MasterTargetElement brender = (MleTitleMetaData.MasterTargetElement) title.getMasterTargets()[1];
		brender.setGenmedia(false);
		brender.setGenscene(false);
		brender.setGenppscript(false);
		brender.setGendpp(false);
		brender.setGengroup(true);
		brender.setActorIdFile("actorid.h");
		brender.setGroupIdFile("groupid.h");

		String xml = marshall(data);
		MleTitleMetaData result = unmarshall(xml);

		MleTitleMetaData.ProjectDataElement resultTitle = (MleTitleMetaData.ProjectDataElement) result.getProjectData()[0];
		MleTitleMetaData.MasterTargetElement resultBrender = (MleTitleMetaData.MasterTargetElement) resultTitle.getMasterTargets()[1];
		assertTrue(resultBrender.hasGengroup());
		assertFalse(resultBrender.hasGenmedia());
		assertFalse(resultBrender.hasGenscene());
		assertFalse(resultBrender.hasGenppscript());
		assertFalse(resultBrender.hasGendpp());
		assertEquals("actorid.h", resultBrender.getActorIdFile());
		assertEquals("groupid.h", resultBrender.getGroupIdFile());

		// The Java2D target, which uses every tool, is not affected.
		MleTitleMetaData.MasterTargetElement resultJava2d = (MleTitleMetaData.MasterTargetElement) resultTitle.getMasterTargets()[0];
		assertTrue(resultJava2d.hasGenmedia());
		assertTrue(resultJava2d.hasGendpp());
	}

	/**
	 * Test that the creation date is written with its time and read back as the
	 * same instant.
	 */
	public void testCreationDateRoundTrip() throws IOException, MetaDataException
	{
		MleTitleMetaData data = createMetaData();
		Calendar date = new GregorianCalendar(2026, Calendar.DECEMBER, 30, 10, 20, 30);
		data.setCreationDate(date);

		String xml = marshall(data);
		assertTrue(xml.contains(" date=\"2026-12-30T10:20:30"));

		MleTitleMetaData result = unmarshall(xml);
		assertNotNull(result.getCreationDate());
		assertEquals(date.getTimeInMillis(), result.getCreationDate().getTimeInMillis());
	}

	/**
	 * Test that a project without a creation date is written without one.
	 */
	public void testNoCreationDate() throws IOException, MetaDataException
	{
		MleTitleMetaData data = createMetaData();
		assertNull(data.getCreationDate());

		String xml = marshall(data);
		assertFalse(xml.contains(" date=\""));
		assertNull(unmarshall(xml).getCreationDate());
	}

	/**
	 * Test that a project with no titles is written and read.
	 */
	public void testEmptyProject() throws IOException, MetaDataException
	{
		MleTitleMetaData data = new MleTitleMetaData();
		data.setProjectData(new Object[0]);

		MleTitleMetaData result = unmarshall(marshall(data));
		assertEquals(0, result.getProjectData().length);
	}

	/**
	 * Test that text that is not XML is reported as an <code>IOException</code>.
	 */
	public void testUnmarshallInvalidXml()
	{
		try {
			m_marshaller.unmarshallMetaData(new ByteArrayInputStream("this is not xml".getBytes("UTF-8")));
			fail("An IOException was expected.");
		} catch (IOException e) {
			// Expected.
		} catch (MetaDataException e) {
			fail("An IOException was expected, not a MetaDataException: " + e.getMessage());
		}
	}

	/**
	 * Test that a project file of another major version is refused.
	 */
	public void testUnmarshallWrongMajorVersion() throws IOException
	{
		String xml = marshall(createMetaData()).replace(
			"major_version=\"" + MleTitleMetaData.MAJOR_VERSION + "\"", "major_version=\"99\"");
		assertUnmarshallRefused(xml, "major value = 99");
	}

	/**
	 * Test that a project file of another minor version is refused.
	 */
	public void testUnmarshallWrongMinorVersion() throws IOException
	{
		String xml = marshall(createMetaData()).replace(
			"minor_version=\"" + MleTitleMetaData.MINOR_VERSION + "\"", "minor_version=\"99\"");
		assertUnmarshallRefused(xml, "minor value = 99");
	}

	/**
	 * Test that a project file of another project type is refused.
	 */
	public void testUnmarshallWrongProjectType() throws IOException
	{
		String xml = marshall(createMetaData()).replace(
			">" + MleTitleMetaData.PROJECT_TYPE + "</project_type>", ">OTHER_TYPE</project_type>");
		assertUnmarshallRefused(xml, "Invalid project type: OTHER_TYPE");
	}

	// Check that unmarshalling the XML throws a MetaDataException with the expected text.
	private void assertUnmarshallRefused(String xml, String expected) throws IOException
	{
		try {
			unmarshall(xml);
			fail("A MetaDataException was expected.");
		} catch (MetaDataException e) {
			assertTrue(e.getMessage(), e.getMessage().contains(expected));
		}
	}

	// Marshall the meta-data into XML text.
	private String marshall(MleTitleMetaData data) throws IOException
	{
		ByteArrayOutputStream stream = new ByteArrayOutputStream();
		m_marshaller.marshallMetaData(stream, data);
		return stream.toString("UTF-8");
	}

	// Unmarshall XML text into meta-data.
	private MleTitleMetaData unmarshall(String xml) throws IOException, MetaDataException
	{
		ProjectMetaData data = m_marshaller.unmarshallMetaData(new ByteArrayInputStream(xml.getBytes("UTF-8")));
		assertTrue(data instanceof MleTitleMetaData);
		return (MleTitleMetaData) data;
	}

	// Create project meta-data with one title and two mastering targets.
	private MleTitleMetaData createMetaData()
	{
		MleTitleMetaData data = new MleTitleMetaData();

		MleTitleMetaData.ProjectDataElement title = data.new ProjectDataElement();
		title.setId("www.wizzerworks.com.teapot.project");
		title.setDwpFile("workprints/teapot.dwp");
		title.setVersion("1.0");

		// A Java2D target that uses every mastering tool.
		MleTitleMetaData.MasterTargetElement java2d = data.new MasterTargetElement();
		java2d.setType("Java2D");
		java2d.setId("www.wizzerworks.com.teapot.java2d");
		java2d.setDigitalPlayprint("gen/teapot.dpp");
		java2d.setVerbose(true);
		java2d.setBigEndian(true);
		java2d.setFixedPoint(false);
		java2d.setDestinationDirectory("src/gen");
		java2d.setCodeGeneration("java");
		java2d.setHeaderPackage("gen");
		java2d.setGengroup(true);
		java2d.setActorIdFile("ActorID.java");
		java2d.setGroupIdFile("GroupID.java");
		java2d.setGenscene(true);
		java2d.setSceneIdFile("SceneID.java");
		java2d.setGenmedia(true);
		java2d.setBomFile("MediaBom.txt");
		java2d.setGenppscript(true);
		java2d.setScriptFile("playprint.py");
		java2d.setTocName("DppTOC");
		java2d.setGendpp(true);
		java2d.setSourceDirectory("src/gen");
		java2d.setScriptPath("src/gen/playprint.py");
		java2d.setTags(Arrays.asList("rehearsal", "debug"));

		// A BRender target with different settings.
		MleTitleMetaData.MasterTargetElement brender = data.new MasterTargetElement();
		brender.setType("BRender");
		brender.setId("www.wizzerworks.com.teapot.brender");
		brender.setDigitalPlayprint("gen/teapot.dpp");
		brender.setVerbose(false);
		brender.setBigEndian(false);
		brender.setFixedPoint(true);
		brender.setDestinationDirectory("gen");
		brender.setCodeGeneration("c++");
		brender.setHeaderPackage("gen");

		title.setMasterTargets(new MleTitleMetaData.MasterTargetElement[] { java2d, brender });
		data.setProjectData(new Object[] { title });

		return data;
	}

}
