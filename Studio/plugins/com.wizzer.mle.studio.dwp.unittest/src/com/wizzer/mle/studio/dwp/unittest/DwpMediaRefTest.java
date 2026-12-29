/*
 * DwpMediaRefTest.java
 */

// COPYRIGHT_BEGIN
//
// The MIT License (MIT)
//
// Copyright (c) 2000-2026 Wizzer Works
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
//  For information concerning this header file, contact Mark S. Millard,
//  of Wizzer Works at msm@wizzerworks.com.
//
//  More information concerning Wizzer Works may be found at
//
//      http://www.wizzerworks.com
//
// COPYRIGHT_END

// Declare package.
package com.wizzer.mle.studio.dwp.unittest;

// Import standard Java packages.
import java.io.FileOutputStream;
import java.util.Vector;

//Import JUnit packages.
import junit.framework.TestCase;

// Import Wizzer Works Framework packages.
import com.wizzer.mle.studio.framework.attribute.Attribute;
import com.wizzer.mle.studio.framework.domain.TableIterator;

// Import Digital Workprint packages.
import com.wizzer.mle.studio.dwp.DwpReader;
import com.wizzer.mle.studio.dwp.attribute.DwpMediaRefAttribute;
import com.wizzer.mle.studio.dwp.attribute.DwpMediaRefSourceAttribute;
import com.wizzer.mle.studio.dwp.attribute.DwpMediaRefTargetAttribute;
import com.wizzer.mle.studio.dwp.attribute.DwpMediaAttribute;
import com.wizzer.mle.studio.dwp.attribute.DwpMediaRefClassAttribute;
import com.wizzer.mle.studio.dwp.domain.DwpTable;

/**
 * This class is a unit test for the Magic Lantern digital Workprint Media Reference
 * items.
 * 
 * @author Mark S. Millard
 */
public class DwpMediaRefTest extends TestCase
{
	static private String DIGITAL_WORKPRINT_TESTFILE = "test.dwp";
	static private FileOutputStream m_file = null;
	static private StringBuffer m_buffer = null;

	/**
	 * Constructor for DwpMediaRefTest.
	 * 
	 * @param name The name of the unit test.
	 */
	public DwpMediaRefTest(String name)
	{
		super(name);
	}

	/**
	 * Executes the test runner.
	 * 
	 * @param args Command line arguments.
	 */
	public static void main(String[] args)
	{
		junit.textui.TestRunner.run(DwpMediaRefTest.class);
	}

	/**
	 * Set up the test case.
	 * 
	 * @see TestCase#setUp()
	 */
	protected void setUp() throws Exception
	{
		System.out.println("Setting up test case for DWP Media Reference.");
		super.setUp();
		
		// Create the file.
		m_file = new FileOutputStream(DIGITAL_WORKPRINT_TESTFILE);
		if (m_file != null)
		{
			// Construct a valid Digital Workprint.
			m_buffer = new StringBuffer();
			m_buffer.append("#DWP 1.0 ascii\n");
			m_buffer.append("( ActorDef MyActor\n");
			m_buffer.append("\t( PropertyDef name string\n");
			m_buffer.append("\t\t( MediaRefClass image MyFace )\n");
			m_buffer.append("\t)\n");
			m_buffer.append(")\n");
			m_buffer.append("( MediaRef movie MyHomeMovies\n");
			m_buffer.append("\t( MediaRefSource +mpg 0\n");
			m_buffer.append("\t\t( Media 0 movie file://../media/home.mpg )\n");
			m_buffer.append("\t)\n");
			m_buffer.append("\t( MediaRefTarget +win32 0\n");
			m_buffer.append("\t\t( Media 0 movie file://../media/home.avi )\n");
			m_buffer.append("\t)\n");
			m_buffer.append(")\n");
			
			// Write the expected contents.
			m_file.write(m_buffer.toString().getBytes());
			
			// Flush the output.
			m_file.flush();
		}
	}

	/**
	 * Tear down the test case.
	 * 
	 * @see TestCase#tearDown()
	 */
	protected void tearDown() throws Exception
	{
		System.out.println("Tearing down test case for DWP Media Reference.");
		super.tearDown();
		
		// Close the file.
		m_file.close();
	}
	
	/**
	 * Test the read() method.
	 */
	public void testRead()
	{
		// Test for success.
		DwpReader reader = new DwpReader(DIGITAL_WORKPRINT_TESTFILE);
		DwpTable table = reader.read();
		TestCase.assertNotNull(table);
		
		// Test that a valid DwpTable was created.
		if (table != null)
		{
			TableIterator iter = new TableIterator(table);
			
			System.out.println("Testing generated DWP domain table contents.");

			// Look for MediaRef items.
			Vector<Attribute> attrs = iter.findAttributes("MediaRef",table.getTopAttribute());
			TestCase.assertEquals(1,attrs.size());
			DwpMediaRefAttribute mrefProperty = (DwpMediaRefAttribute) attrs.elementAt(0);
			TestCase.assertEquals("MediaRef movie MyHomeMovies",mrefProperty.toString());
			TestCase.assertEquals("movie MyHomeMovies",mrefProperty.getStringValue());
			// Look for MediaRefSource items.
			attrs = iter.findAttributes("MediaRefSource",table.getTopAttribute());
			TestCase.assertEquals(1,attrs.size());
			DwpMediaRefSourceAttribute mrefSrcProperty = (DwpMediaRefSourceAttribute) attrs.elementAt(0);
			TestCase.assertEquals("MediaRefSource +mpg 0",mrefSrcProperty.toString());
			TestCase.assertEquals("0",mrefSrcProperty.getStringValue());
			// Look for MediaRefTarget items.
			attrs = iter.findAttributes("MediaRefTarget",table.getTopAttribute());
			TestCase.assertEquals(1,attrs.size());
			DwpMediaRefTargetAttribute mrefTargetProperty = (DwpMediaRefTargetAttribute) attrs.elementAt(0);
			TestCase.assertEquals("MediaRefTarget +win32 0",mrefTargetProperty.toString());
			TestCase.assertEquals("0",mrefTargetProperty.getStringValue());
			// Look for Media items.
			attrs = iter.findAttributes("Media",table.getTopAttribute());
			TestCase.assertEquals(2,attrs.size());
			DwpMediaAttribute mediaProperty = (DwpMediaAttribute) attrs.elementAt(0);
			TestCase.assertEquals("Media 0 movie file://../media/home.mpg",mediaProperty.toString());
			TestCase.assertEquals("0 movie file://../media/home.mpg",mediaProperty.getStringValue());
			mediaProperty = (DwpMediaAttribute) attrs.elementAt(1);
			TestCase.assertEquals("Media 0 movie file://../media/home.avi",mediaProperty.toString());
			TestCase.assertEquals("0 movie file://../media/home.avi",mediaProperty.getStringValue());
			// Look for MediaRefClass items.
			attrs = iter.findAttributes("MediaRefClass",table.getTopAttribute());
			TestCase.assertEquals(1,attrs.size());
			DwpMediaRefClassAttribute mrefclassProperty = (DwpMediaRefClassAttribute) attrs.elementAt(0);
			TestCase.assertEquals("MediaRefClass image MyFace",mrefclassProperty.toString());
			TestCase.assertEquals("image MyFace",mrefclassProperty.getStringValue());
		}
	}
	
	// Load the required DLL.
	static
	{
		System.loadLibrary("DwpReader");
	}

}
