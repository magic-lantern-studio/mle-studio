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
package com.wizzer.mle.studio.framework.unittest;

// Import JUnit packages.
import junit.framework.TestCase;

// Import Eclipse packages.
import org.eclipse.jface.window.Window;

// Import Magic Lantern Tool Framework packages.
import com.wizzer.mle.studio.framework.ui.Console;

/**
 * This class is a unit test for com.wizzer.mle.studio.framework.ui.Console.
 * 
 * @author Mark S. Millard
 */
public class ConsoleTest extends TestCase
{
	/**
	 * Constructor for ConsoleTest.
	 * 
	 * @param name
	 */
	public ConsoleTest(String name)
	{
		super(name);
	}

	/**
	 * Executes the test runner.
	 * 
	 * @param args Command line arguements.
	 */
	public static void main(String[] args)
	{
		junit.textui.TestRunner.run(ConsoleTest.class);
	}

	/**
	 * Set up the test case.
	 * 
	 * @see TestCase#setUp()
	 */
	protected void setUp() throws Exception
	{
		super.setUp();
	}

	/**
	 * Tear down the test case.
	 * 
	 * @see TestCase#tearDown()
	 */
	protected void tearDown() throws Exception
	{
		super.tearDown();
	}

	// Note: This test will not allow the user to exit because the ConsoleWindow overrides
	// handleShellCloseEvent(). This is done on behalf of the Wizzer Works Plugin Framework.
	// Another way should be provided by the unit test to exit, e.g. pressing the ESC key.
	
	/**
	 * Test the <code>Console</code>.
	 */
	public void testConsole()
	{
		// Console wraps System.out, so closing it would close System.out. The test ends
		// when the user closes the window instead.
		@SuppressWarnings("resource")
		Console console = new Console();
		console.setVisible(true);
		console.setName("Console Unit Test",true);
		console.enableTimestamp(true);
		
		for (int i = 0; i < 100; i++) {
			console.println("Test output " + i);
		}

		// Dispatch events since we are not blocking.
		Window consoleWindow = console.getWindow();
		while (! consoleWindow.getShell().isDisposed()) {
			if (! consoleWindow.getShell().getDisplay().readAndDispatch()) {
				consoleWindow.getShell().getDisplay().sleep();
			}
		}
	}
	
}
