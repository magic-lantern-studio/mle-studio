// COPYRIGHT_BEGIN
//
// The MIT License (MIT)
//
// Copyright (c) 2026 Wizzer Works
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

package com.wizzer.mle.studio.dwp.viewer;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.text.BadLocationException;
import javax.swing.text.JTextComponent;

/**
 * A dialog that finds text in the editor, and optionally replaces it. It does
 * not block, so the editor can be used while it is open.
 */
final class FindReplaceDialog extends JDialog
{
	private final JTextComponent m_editor;
	private final JTextField m_find = new JTextField(24);
	private final JTextField m_replace = new JTextField(24);
	private final JCheckBox m_matchCase = new JCheckBox("Match case");
	private final JCheckBox m_wrap = new JCheckBox("Wrap around", true);
	private final JLabel m_status = new JLabel(" ");
	private final IntConsumer m_found;

	/**
	 * @param found Called with the place in the text of each match that Find Next selects.
	 */
	FindReplaceDialog(Frame owner, JTextComponent editor, boolean withReplace, IntConsumer found)
	{
		super(owner, withReplace ? "Find and Replace" : "Find", false);
		m_editor = editor;
		m_found = found;

		JPanel fields = new JPanel(new GridBagLayout());
		fields.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
		GridBagConstraints c = new GridBagConstraints();
		c.insets = new Insets(2, 2, 2, 2);
		c.anchor = GridBagConstraints.WEST;
		c.gridx = 0;
		c.gridy = 0;
		fields.add(new JLabel("Find:"), c);
		c.gridx = 1;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.weightx = 1;
		fields.add(m_find, c);
		if (withReplace)
		{
			c.gridx = 0;
			c.gridy = 1;
			c.fill = GridBagConstraints.NONE;
			c.weightx = 0;
			fields.add(new JLabel("Replace with:"), c);
			c.gridx = 1;
			c.fill = GridBagConstraints.HORIZONTAL;
			c.weightx = 1;
			fields.add(m_replace, c);
		}
		c.gridx = 1;
		c.gridy = 2;
		c.fill = GridBagConstraints.NONE;
		JPanel options = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		options.add(m_matchCase);
		options.add(m_wrap);
		fields.add(options, c);
		c.gridy = 3;
		fields.add(m_status, c);

		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
		JButton findNext = new JButton("Find Next");
		findNext.addActionListener(e -> findNext());
		buttons.add(findNext);
		if (withReplace)
		{
			JButton replace = new JButton("Replace");
			replace.addActionListener(e -> replace());
			buttons.add(replace);
			JButton replaceAll = new JButton("Replace All");
			replaceAll.addActionListener(e -> replaceAll());
			buttons.add(replaceAll);
		}
		JButton close = new JButton("Close");
		close.addActionListener(e -> setVisible(false));
		buttons.add(close);

		add(fields, BorderLayout.CENTER);
		add(buttons, BorderLayout.SOUTH);
		getRootPane().setDefaultButton(findNext);
		pack();
		setLocationRelativeTo(owner);
	}

	/** Shows the dialog, with the selected text of the editor to find. */
	void open()
	{
		String selected = m_editor.getSelectedText();
		if (selected != null && ! selected.isEmpty() && selected.indexOf('\n') < 0)
			m_find.setText(selected);
		m_status.setText(" ");
		setVisible(true);
		m_find.requestFocusInWindow();
		m_find.selectAll();
	}

	private String text()
	{
		try
		{
			return m_editor.getDocument().getText(0, m_editor.getDocument().getLength());
		}
		catch (BadLocationException e)
		{
			throw new IllegalStateException(e);
		}
	}

	/** The index of <code>find</code> in <code>text</code> at or after <code>from</code>, or -1. */
	private int indexOf(String text, String find, int from)
	{
		for (int i = from; i + find.length() <= text.length(); i++)
			if (text.regionMatches(! m_matchCase.isSelected(), i, find, 0, find.length()))
				return i;
		return -1;
	}

	private void select(int start, int end)
	{
		m_editor.select(start, end);
		m_editor.getCaret().setSelectionVisible(true);	// Keep it shown while the dialog has the focus.
	}

	private boolean findNext()
	{
		String find = m_find.getText();
		if (find.isEmpty())
			return false;
		String text = text();
		int at = indexOf(text, find, m_editor.getSelectionEnd());
		if (at < 0 && m_wrap.isSelected())
			at = indexOf(text, find, 0);
		if (at < 0)
		{
			m_status.setText("Not found");
			return false;
		}
		select(at, at + find.length());
		m_found.accept(at);
		m_status.setText(" ");
		return true;
	}

	private boolean selectionIsFound()
	{
		String selected = m_editor.getSelectedText();
		return selected != null && ! selected.isEmpty()
			&& selected.equalsIgnoreCase(m_find.getText()) && (! m_matchCase.isSelected() || selected.equals(m_find.getText()));
	}

	private void replace()
	{
		if (selectionIsFound())
		{
			m_editor.replaceSelection(m_replace.getText());
		}
		findNext();
	}

	private void replaceAll()
	{
		String find = m_find.getText();
		if (find.isEmpty())
			return;
		String text = text();
		List<Integer> at = new ArrayList<>();
		for (int i = indexOf(text, find, 0); i >= 0; i = indexOf(text, find, i + find.length()))
			at.add(i);
		try
		{
			// From the end, so that the places that are left stay right.
			for (int k = at.size() - 1; k >= 0; k--)
			{
				if (m_editor.getDocument() instanceof javax.swing.text.AbstractDocument document)
					document.replace(at.get(k), find.length(), m_replace.getText(), null);
			}
		}
		catch (BadLocationException e)
		{
			throw new IllegalStateException(e);
		}
		m_status.setText(at.size() + (at.size() == 1 ? " replacement" : " replacements"));
	}
}
