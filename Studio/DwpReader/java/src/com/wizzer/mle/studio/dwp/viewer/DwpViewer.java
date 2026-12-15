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
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Rectangle2D;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTree;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;

import com.wizzer.mle.studio.dwp.DwpReader;
import com.wizzer.mle.studio.dwp.attribute.DwpItemAttribute;
import com.wizzer.mle.studio.dwp.domain.DwpTable;
import com.wizzer.mle.studio.framework.attribute.Attribute;

/**
 * A viewer and editor of Magic Lantern Digital Workprints, without Eclipse.
 * <p>
 * The items of the workprint are shown in a tree on the left, as DwpReader
 * reads them, and the workprint itself is in a text editor on the right.
 * Selecting an item in the tree shows that item in the text. The tree is read
 * again from the text a moment after the text changes.
 * </p>
 */
public final class DwpViewer extends JFrame
{
	private static final String NAME = "Digital Workprint Viewer";
	private static final int REFRESH_MILLISECONDS = 600;

	private static final String COPYRIGHT = """
		Copyright (c) 2000-2026 Wizzer Works

		The MIT License (MIT)

		Permission is hereby granted, free of charge, to any person obtaining a copy \
		of this software and associated documentation files (the "Software"), to deal \
		in the Software without restriction, including without limitation the rights \
		to use, copy, modify, merge, publish, distribute, sublicense, and/or sell \
		copies of the Software, and to permit persons to whom the Software is \
		furnished to do so, subject to the following conditions:

		The above copyright notice and this permission notice shall be included in all \
		copies or substantial portions of the Software.

		THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR \
		IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, \
		FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE \
		AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER \
		LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, \
		OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE \
		SOFTWARE.

		More information about Wizzer Works is at http://www.wizzerworks.com""";

	/** What a node of the tree holds: its text, and where the item is in the editor. */
	private record Entry(String label, WorkprintIndex.Span span)
	{
		@Override
		public String toString()
		{
			return label;
		}
	}

	private final JTextArea m_text = new JTextArea();
	private final JLabel m_status = new JLabel("No workprint");
	private final JTree m_tree = new JTree(new DefaultTreeModel(new DefaultMutableTreeNode(NAME)));
	private final Timer m_refresh = new Timer(REFRESH_MILLISECONDS, e -> showTree());
	private final DefaultHighlighter.DefaultHighlightPainter m_painter =
		new DefaultHighlighter.DefaultHighlightPainter(new Color(255, 235, 150));
	private Object m_highlight;
	private String m_filter;		// The tag that the tree is limited to, or null.
	private boolean m_syncing;		// The tree selection is being set to follow the text.
	private Set<String> m_tags = new TreeSet<>();	// The tags in the workprint.
	private FindReplaceDialog m_findDialog;
	private FindReplaceDialog m_replaceDialog;

	private File m_file;
	private boolean m_modified;
	private boolean m_loading;
	private boolean m_crlf;

	private DwpViewer()
	{
		m_refresh.setRepeats(false);

		m_text.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
		m_text.setTabSize(4);
		m_text.getDocument().addDocumentListener(new DocumentListener()
		{
			public void insertUpdate(DocumentEvent e)
			{
				changed();
			}

			public void removeUpdate(DocumentEvent e)
			{
				changed();
			}

			public void changedUpdate(DocumentEvent e)
			{}
		});

		m_tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
		m_tree.addTreeSelectionListener(e ->
		{
			if (! m_syncing && m_tree.getLastSelectedPathComponent() instanceof DefaultMutableTreeNode node
				&& node.getUserObject() instanceof Entry entry && entry.span() != null)
				show(entry.span());
		});

		JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(m_tree), new JScrollPane(m_text));
		split.setDividerLocation(320);
		split.setResizeWeight(0.3);
		add(split, BorderLayout.CENTER);

		JPanel statusPanel = new JPanel(new BorderLayout());
		statusPanel.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(1, 0, 0, 0, Color.LIGHT_GRAY), BorderFactory.createEmptyBorder(3, 8, 3, 8)));
		statusPanel.add(m_status, BorderLayout.CENTER);
		add(statusPanel, BorderLayout.SOUTH);

		setJMenuBar(createMenuBar());
		setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
		addWindowListener(new WindowAdapter()
		{
			@Override
			public void windowClosing(WindowEvent e)
			{
				exit();
			}
		});
		setPreferredSize(new Dimension(1000, 650));
		updateTitle();
		pack();
		setLocationRelativeTo(null);
	}

	private JMenuBar createMenuBar()
	{
		int shortcut = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
		JMenuBar bar = new JMenuBar();

		JMenu file = new JMenu("File");
		file.setMnemonic(KeyEvent.VK_F);
		file.add(item("Open...", KeyEvent.VK_O, shortcut, this::open));
		file.add(item("Save", KeyEvent.VK_S, shortcut, this::save));
		file.add(item("Save As...", KeyEvent.VK_S, shortcut | java.awt.event.InputEvent.SHIFT_DOWN_MASK, this::saveAs));
		file.add(item("Close", KeyEvent.VK_W, shortcut, this::close));
		file.addSeparator();
		file.add(item("Exit", KeyEvent.VK_Q, shortcut, this::exit));
		bar.add(file);

		JMenu edit = new JMenu("Edit");
		edit.setMnemonic(KeyEvent.VK_E);
		edit.add(item("Find...", KeyEvent.VK_F, shortcut, () ->
		{
			if (m_findDialog == null)
				m_findDialog = new FindReplaceDialog(this, m_text, false, this::showInTree);
			m_findDialog.open();
		}));
		edit.add(item("Find and Replace...", KeyEvent.VK_H, shortcut, () ->
		{
			if (m_replaceDialog == null)
				m_replaceDialog = new FindReplaceDialog(this, m_text, true, this::showInTree);
			m_replaceDialog.open();
		}));
		edit.addSeparator();
		edit.add(item("Filter on Tag...", KeyEvent.VK_T, shortcut, this::filterOnTag));
		bar.add(edit);

		JMenu about = new JMenu("About");
		about.setMnemonic(KeyEvent.VK_A);
		about.add(item("About " + NAME, 0, 0, () -> JOptionPane.showMessageDialog(this,
			new JScrollPane(aboutText()), "About " + NAME, JOptionPane.INFORMATION_MESSAGE)));
		bar.add(about);
		return bar;
	}

	private static JTextArea aboutText()
	{
		JTextArea area = new JTextArea(COPYRIGHT, 16, 60);
		area.setEditable(false);
		area.setLineWrap(true);
		area.setWrapStyleWord(true);
		area.setCaretPosition(0);
		return area;
	}

	private static JMenuItem item(String name, int key, int modifiers, Runnable action)
	{
		JMenuItem item = new JMenuItem(name);
		if (key != 0)
			item.setAccelerator(KeyStroke.getKeyStroke(key, modifiers));
		item.addActionListener(e -> action.run());
		return item;
	}

	// ---- Files ----

	private void open()
	{
		if (! confirmDiscard())
			return;
		JFileChooser chooser = new JFileChooser(m_file == null ? null : m_file.getParentFile());
		if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION)
			load(chooser.getSelectedFile());
	}

	/** Shows the workprint in a file. */
	void load(File file)
	{
		String text;
		try
		{
			text = Files.readString(file.toPath(), StandardCharsets.UTF_8);
		}
		catch (IOException | RuntimeException e)
		{
			error("Could not read " + file + ":\n" + e.getMessage());
			return;
		}
		m_crlf = text.contains("\r\n");
		m_loading = true;
		m_text.setText(text.replace("\r\n", "\n"));
		m_text.setCaretPosition(0);
		m_loading = false;
		m_file = file;
		m_modified = false;
		showTree();
		updateTitle();
	}

	private boolean save()
	{
		return (m_file == null) ? saveAs() : write(m_file);
	}

	private boolean saveAs()
	{
		JFileChooser chooser = new JFileChooser(m_file == null ? null : m_file.getParentFile());
		if (m_file != null)
			chooser.setSelectedFile(m_file);
		if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION)
			return false;
		File file = chooser.getSelectedFile();
		if (file.exists() && ! file.equals(m_file) && JOptionPane.showConfirmDialog(this,
			file + " exists. Replace it?", "Save As", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
			return false;
		return write(file);
	}

	private boolean write(File file)
	{
		try
		{
			String text = m_text.getText();
			Files.writeString(file.toPath(), m_crlf ? text.replace("\n", "\r\n") : text, StandardCharsets.UTF_8);
		}
		catch (IOException | RuntimeException e)
		{
			error("Could not write " + file + ":\n" + e.getMessage());
			return false;
		}
		m_file = file;
		m_modified = false;
		updateTitle();
		return true;
	}

	/** Closes the workprint, leaving the viewer empty. */
	private void close()
	{
		if (! confirmDiscard())
			return;
		m_loading = true;
		m_text.setText("");
		m_loading = false;
		m_file = null;
		m_modified = false;
		m_crlf = false;
		showTree();
		updateTitle();
	}

	/** Closes the window, and so ends the viewer, unless the user cancels. */
	private void exit()
	{
		if (confirmDiscard())
			dispose();
	}

	/** Asks what to do with changes that are not saved; returns false if the user cancels. */
	private boolean confirmDiscard()
	{
		if (! m_modified)
			return true;
		int answer = JOptionPane.showConfirmDialog(this,
			"Save changes to " + (m_file == null ? "the workprint" : m_file.getName()) + "?",
			NAME, JOptionPane.YES_NO_CANCEL_OPTION);
		if (answer == JOptionPane.YES_OPTION)
			return save();
		return answer == JOptionPane.NO_OPTION;
	}

	private void error(String message)
	{
		JOptionPane.showMessageDialog(this, message, NAME, JOptionPane.ERROR_MESSAGE);
	}

	private void updateTitle()
	{
		setTitle((m_modified ? "*" : "") + (m_file == null ? "Untitled" : m_file.getName()) + " - " + NAME);
	}

	private void changed()
	{
		if (m_loading)
			return;
		if (! m_modified)
		{
			m_modified = true;
			updateTitle();
		}
		m_refresh.restart();
	}

	// ---- Tree ----

	/** Reads the text with DwpReader, and shows its items in the tree. */
	private void showTree()
	{
		String text = m_text.getText();
		Set<String> expanded = expandedPaths();
		String name = m_file == null ? NAME : m_file.getName();
		DefaultMutableTreeNode root = new DefaultMutableTreeNode(m_filter == null ? name : name + " (tag " + m_filter + ")");
		DwpTable table = read(text);
		m_tags = new TreeSet<>();
		if (table == null)
		{
			if (! text.isBlank())
				root.add(new DefaultMutableTreeNode("(could not be read)"));
		}
		else
		{
			Map<DwpItemAttribute, WorkprintIndex.Span> spans = WorkprintIndex.locate(table, text);
			for (DwpItemAttribute attribute : WorkprintIndex.attributes(table))
				m_tags.addAll(attribute.getTags());
			for (Attribute child : table.getDwpElements().getChildren())
			{
				DefaultMutableTreeNode node = node((DwpItemAttribute) child, spans, m_filter);
				if (node != null)
					root.add(node);
			}
			if (m_filter != null && root.getChildCount() == 0)
				root.add(new DefaultMutableTreeNode("(no items with the tag " + m_filter + ")"));
		}
		m_tree.setModel(new DefaultTreeModel(root));
		m_tree.expandPath(new TreePath(root));
		restore(expanded);
		updateStatus(text, table, root);
	}

	/** Tells in the status panel what the tree shows, and the filter if there is one. */
	private void updateStatus(String text, DwpTable table, DefaultMutableTreeNode root)
	{
		if (table == null)
		{
			m_status.setText(text.isBlank() ? "No workprint" : "The workprint could not be read");
			return;
		}
		int all = WorkprintIndex.attributes(table).size();
		int shown = 0;
		for (Enumeration<TreeNode> nodes = root.preorderEnumeration(); nodes.hasMoreElements();)
			if (nodes.nextElement() instanceof DefaultMutableTreeNode node && node.getUserObject() instanceof Entry)
				shown++;
		m_status.setText(m_filter == null
			? all + (all == 1 ? " item" : " items")
			: "Filter on tag " + m_filter + ": " + shown + " of " + all + (all == 1 ? " item" : " items") + " shown");
	}

	/**
	 * The node of an item and its children. With a tag, only the items that have
	 * the tag are kept, with everything inside them, and the items that lead to
	 * them; the result is null if there are none.
	 */
	private static DefaultMutableTreeNode node(DwpItemAttribute attribute, Map<DwpItemAttribute, WorkprintIndex.Span> spans, String tag)
	{
		boolean match = tag == null || attribute.getTags().contains(tag);
		DefaultMutableTreeNode node = new DefaultMutableTreeNode(new Entry(WorkprintIndex.labelOf(attribute), spans.get(attribute)));
		for (Attribute child : attribute.getChildren())
		{
			DefaultMutableTreeNode kept = node((DwpItemAttribute) child, spans, match ? null : tag);
			if (kept != null)
				node.add(kept);
		}
		return (match || node.getChildCount() > 0) ? node : null;
	}

	/** Asks for a tag, and limits the tree to the items with it. The text is not changed. */
	private void filterOnTag()
	{
		JComboBox<String> tags = new JComboBox<>();
		tags.setEditable(true);
		tags.addItem("");
		m_tags.forEach(tags::addItem);
		tags.setSelectedItem(m_filter == null ? "" : m_filter);
		JPanel panel = new JPanel(new BorderLayout(0, 6));
		panel.add(new JLabel("Show only the items with this tag. Leave it empty to show all."), BorderLayout.NORTH);
		panel.add(tags, BorderLayout.CENTER);
		if (JOptionPane.showConfirmDialog(this, panel, "Filter on Tag", JOptionPane.OK_CANCEL_OPTION,
			JOptionPane.QUESTION_MESSAGE) != JOptionPane.OK_OPTION)
			return;
		String tag = String.valueOf(tags.getEditor().getItem()).trim();
		if (tag.startsWith("+"))
			tag = tag.substring(1);
		m_filter = tag.isEmpty() ? null : tag;
		showTree();
		if (m_filter != null)
			expandAll();
	}

	private void expandAll()
	{
		for (int row = 0; row < m_tree.getRowCount(); row++)
			m_tree.expandRow(row);
	}

	/** Selects the item of the tree that is at a place in the text, and shows it. */
	private void showInTree(int position)
	{
		DefaultMutableTreeNode best = null;
		int bestLength = Integer.MAX_VALUE;
		DefaultMutableTreeNode root = (DefaultMutableTreeNode) m_tree.getModel().getRoot();
		for (Enumeration<TreeNode> nodes = root.preorderEnumeration(); nodes.hasMoreElements();)
			if (nodes.nextElement() instanceof DefaultMutableTreeNode node && node.getUserObject() instanceof Entry entry
				&& entry.span() != null && entry.span().start() <= position && position < entry.span().end()
				&& entry.span().end() - entry.span().start() < bestLength)
			{
				best = node;
				bestLength = entry.span().end() - entry.span().start();
			}
		m_syncing = true;	// So that the text stays where the match is.
		try
		{
			if (best == null)
				m_tree.clearSelection();
			else
			{
				TreePath path = new TreePath(best.getPath());
				m_tree.setSelectionPath(path);
				m_tree.scrollPathToVisible(path);
			}
		}
		finally
		{
			m_syncing = false;
		}
	}

	/** DwpReader prints each workprint that it reads from bytes; that is kept out of the console. */
	private static DwpTable read(String text)
	{
		if (text.isBlank())
			return null;
		PrintStream console = System.out;
		System.setOut(new PrintStream(OutputStream.nullOutputStream()));
		try
		{
			return new DwpReader(text.getBytes(StandardCharsets.UTF_8)).read();
		}
		finally
		{
			System.setOut(console);
		}
	}

	/** The nodes that are open, each as the numbers of the children that lead to it. */
	private Set<String> expandedPaths()
	{
		Set<String> paths = new HashSet<>();
		Object root = m_tree.getModel().getRoot();
		Enumeration<TreePath> open = m_tree.getExpandedDescendants(new TreePath(root));
		if (open != null)
			for (TreePath path : Collections.list(open))
				paths.add(indexes(path));
		return paths;
	}

	private String indexes(TreePath path)
	{
		StringBuilder indexes = new StringBuilder();
		for (int k = 1; k < path.getPathCount(); k++)
			indexes.append('/').append(m_tree.getModel().getIndexOfChild(path.getPathComponent(k - 1), path.getPathComponent(k)));
		return indexes.toString();
	}

	private void restore(Set<String> expanded)
	{
		List<TreePath> paths = new ArrayList<>();
		for (String indexes : expanded)
		{
			Object node = m_tree.getModel().getRoot();
			List<Object> path = new ArrayList<>(List.of(node));
			for (String index : indexes.split("/"))
			{
				if (index.isEmpty())
					continue;
				int k = Integer.parseInt(index);
				if (k >= m_tree.getModel().getChildCount(node))
				{
					path = null;
					break;
				}
				node = m_tree.getModel().getChild(node, k);
				path.add(node);
			}
			if (path != null)
				paths.add(new TreePath(path.toArray()));
		}
		paths.forEach(m_tree::expandPath);
	}

	// ---- Text ----

	/** Marks an item in the text, and scrolls so that it is at the top. */
	private void show(WorkprintIndex.Span span)
	{
		int end = Math.min(span.end(), m_text.getDocument().getLength());
		int start = Math.min(span.start(), end);
		try
		{
			if (m_highlight != null)
				m_text.getHighlighter().removeHighlight(m_highlight);
			m_highlight = m_text.getHighlighter().addHighlight(start, end, m_painter);
			m_text.setCaretPosition(start);
			Rectangle2D top = m_text.modelToView2D(start);
			if (top != null && m_text.getParent() instanceof JViewport viewport)
				viewport.setViewPosition(new Point(0, (int) top.getY()));
		}
		catch (BadLocationException e)
		{
			// The text changed since the tree was made; the tree is about to be made again.
		}
	}

	public static void main(String[] args)
	{
		try
		{
			System.loadLibrary("DwpReader");
		}
		catch (UnsatisfiedLinkError e)
		{
			System.err.println("The DwpReader library was not found. Put it on java.library.path: " + e.getMessage());
			System.exit(1);
		}
		SwingUtilities.invokeLater(() ->
		{
			DwpViewer viewer = new DwpViewer();
			viewer.setVisible(true);
			if (args.length > 0)
				viewer.load(new File(args[0]));
		});
	}
}
