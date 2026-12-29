/*
 * DwpLaunchEditorHandler.java
 */

// COPYRIGHT_BEGIN
//
// The MIT License (MIT)
//
// Copyright (c) 2000-2020 Wizzer Works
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
package com.wizzer.mle.studio.dwp.action;

// Import standard Java packages.
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

// Import Eclipse packages.
import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IAdaptable;
import org.eclipse.core.runtime.QualifiedName;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.handlers.HandlerUtil;
import org.eclipse.ui.ide.IDE;

// Import Digital Workprint packages.
import com.wizzer.mle.studio.dwp.DwpLog;
import com.wizzer.mle.studio.dwp.editor.DwpEditorInput;
import com.wizzer.mle.studio.dwp.editor.DwpResource;
import com.wizzer.mle.studio.dwp.editor.DwpTableEditor;
import com.wizzer.mle.studio.dwp.editor.IDwpResource;

/**
 * This class is a command handler that is contributed into a popup menu for
 * Digital Workprint files. It is used to launch the Magic Lantern DWP editors.
 * <p>
 * The Magic Lantern DWP editors include:
 * <ul>
 * <li>Digital Workprint Table Editor</li>
 * </ul>
 * </p>
 * 
 * @author Mark S. Millard
 */
public class DwpLaunchEditorHandler extends AbstractHandler
{
	// The magic indicating whether a file is an ASCII DWP or not.
	private static String DWP_HEADER_MAGIC = "#DWP 1.0 ascii";

	/**
	 * The default constructor.
	 */
	public DwpLaunchEditorHandler()
	{
		super();
	}

	/**
	 * Launch the editor for each of the selected Digital Workprint files.
	 * 
	 * @param event The execution event, which carries the current selection.
	 * 
	 * @return <b>null</b> is always returned.
	 * 
	 * @throws ExecutionException This exception is thrown if there is no active
	 * Workbench window.
	 * 
	 * @see org.eclipse.core.commands.IHandler#execute(org.eclipse.core.commands.ExecutionEvent)
	 */
	public Object execute(ExecutionEvent event) throws ExecutionException
	{
		IWorkbenchPage page = HandlerUtil.getActiveWorkbenchWindowChecked(event).getActivePage();
		
		List<IFile> files = getSelectedFiles(HandlerUtil.getCurrentSelection(event));
		for (IFile file : files)
		{
			activateEditor(page, file);
		}
		
		return null;
	}
	
	// Activate the editor for the specified file.
	private boolean activateEditor(IWorkbenchPage page, IFile file)
	{
		boolean status = false;
		
		DwpLog.logInfo("Launching DWP editor for " + file.getName());
		
		try {
			// Make sure the file can be editted with a DWP Table tool.
			QualifiedName key = new QualifiedName(IDwpResource.DWP_QUALIFIER,
				IDwpResource.DWP_EDITOR_PROPERTY);
			String value = file.getPersistentProperty(key);
			if (value != null)
			{
				if (value.equals(DwpResource.DWP_EDITOR_VALUE))
				{
					// Open the editor for the DWP.
					DwpEditorInput input = new DwpEditorInput(file);
					if (IDE.openEditor(page, input, DwpTableEditor.getID(), true) != null)
						status = true;
				}
			}
		} catch (PartInitException ex)
		{
			DwpLog.logError(ex,"Unable to show DWP Table Editor for " + file.getName());
		} catch (CoreException ex)
		{
			DwpLog.logError(ex,"Unable to show DWP Table Editor for " + file.getName());
		}
		
		return status;
	}

	// Get the files in the selection that can be edited with a DWP Table tool.
	private List<IFile> getSelectedFiles(ISelection selection)
	{
		List<IFile> newFiles = new ArrayList<IFile>();
		IFile file = null;
		
		// Process the selection list.
		if (selection instanceof IStructuredSelection)
		{
			IStructuredSelection ss = (IStructuredSelection) selection;
			for (Iterator<?> iter = ss.iterator(); iter.hasNext(); )
			{
				Object obj = iter.next();
				
				if (obj instanceof IFile)
				{
					file = (IFile) obj;
				}
				else if (obj instanceof IAdaptable)
				{
					IAdaptable a = (IAdaptable) obj;
					IResource res = a.getAdapter(IResource.class);
					if (res instanceof IFile)
						file = (IFile) res;
				}
				
				if ((file != null) && (file.isSynchronized(IResource.DEPTH_ZERO)))
				{
					try
					{
						// Select the file only if it has the qualified property value.
						QualifiedName key = new QualifiedName(IDwpResource.DWP_QUALIFIER,
							IDwpResource.DWP_EDITOR_PROPERTY);
						String value = file.getPersistentProperty(key);
						if (value != null)
						{
							if (value.equals(DwpResource.DWP_EDITOR_VALUE))
							{
								// Add the file to the list to edit.
								newFiles.add(file);
							}
						} else if (isDwpASCII(file))
						{
							// The file is a DWP in ASCII format. Add the missing
							// qualification key/value pair. Note that the file was
							// probably added to the project externally, and not through
							// a Magic Lantern tool.
							file.setPersistentProperty(key,DwpResource.DWP_EDITOR_VALUE);
							
							// Add the file to the list to edit.
							newFiles.add(file);
						}
					} catch (CoreException ex)
					{
						DwpLog.logError(ex,"Unable to obtain property on " + file.getName());
					}
				}
			}
		}
		
		return newFiles;
	}

	// Test to see if the file resource is a Digital Workprint in ASCII format.
	private boolean isDwpASCII(IFile file)
	{
		boolean retValue = false;
		
		if ((file != null) && (file.isSynchronized(IResource.DEPTH_ZERO)))
		{
			try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getContents())))
			{
				// Get the first line in the file.
				retValue = DWP_HEADER_MAGIC.equals(reader.readLine());
			} catch (CoreException ex)
			{
				DwpLog.logError(ex,"Unable to determine if file is a Digital Workprint.");
			} catch (IOException ex)
			{
				DwpLog.logError(ex,"Unable to determine if file is a Digital Workprint.");
			}
		}
		
		return retValue;
	}
}
