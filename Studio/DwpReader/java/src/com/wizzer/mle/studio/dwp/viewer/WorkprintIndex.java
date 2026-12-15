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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.wizzer.mle.studio.dwp.attribute.DwpItemAttribute;
import com.wizzer.mle.studio.dwp.domain.DwpTable;
import com.wizzer.mle.studio.framework.attribute.Attribute;

/**
 * Finds where the items of a table are in the text of a Digital Workprint.
 * <p>
 * The table that DwpReader builds does not say where its items came from. The
 * text is scanned for its items (each starts with a left parenthesis), and the
 * items of the table, in the same order, are matched with them by their kind
 * and first argument. An item of the text that the table has no attribute for
 * is skipped.
 * </p>
 */
final class WorkprintIndex
{
	/** A range of the text; <code>end</code> is not part of it. */
	record Span(int start, int end)
	{}

	/** An item found in the text. */
	record TextItem(String keyword, String first, int start, int end)
	{}

	private WorkprintIndex()
	{}

	/** The items of the text, parents before their children. */
	static List<TextItem> scan(String text)
	{
		List<Integer> open = new ArrayList<>();	// Indexes of the items not yet closed.
		List<String[]> heads = new ArrayList<>();
		List<int[]> ranges = new ArrayList<>();	// start, end
		int i = 0, n = text.length();
		boolean lineStart = true;
		while (i < n)
		{
			char c = text.charAt(i);
			if (c == '\n')
			{
				lineStart = true;
				i++;
				continue;
			}
			if (lineStart && c == '#')	// A comment.
			{
				while (i < n && text.charAt(i) != '\n')
					i++;
				continue;
			}
			if (! Character.isWhitespace(c))
				lineStart = false;
			if (c == '"')	// A string, which can hold parentheses.
			{
				i++;
				while (i < n && text.charAt(i) != '"' && text.charAt(i) != '\n')
					i += (text.charAt(i) == '\\') ? 2 : 1;
				i++;
			}
			else if (c == '(')
			{
				String[] head = head(text, i + 1);
				heads.add(head);
				ranges.add(new int[] { i, n });
				open.add(ranges.size() - 1);
				i++;
			}
			else if (c == ')')
			{
				if (! open.isEmpty())
					ranges.get(open.remove(open.size() - 1))[1] = i + 1;
				i++;
			}
			else
				i++;
		}

		List<TextItem> items = new ArrayList<>();
		for (int k = 0; k < heads.size(); k++)
			items.add(new TextItem(heads.get(k)[0], heads.get(k)[1], ranges.get(k)[0], ranges.get(k)[1]));
		return items;
	}

	/** The keyword of the item, and the first word after it that is not a tag. */
	private static String[] head(String text, int from)
	{
		int[] at = { from };
		String keyword = token(text, at);
		String first = null;
		if (keyword != null)
		{
			// The tags follow the keyword.
			first = token(text, at);
			while (first != null && first.startsWith("+"))
				first = token(text, at);
		}
		return new String[] { keyword, first };
	}

	/** The word at <code>at[0]</code>, without quotes; it ends at a parenthesis. */
	private static String token(String text, int[] at)
	{
		int i = at[0], n = text.length();
		while (i < n && Character.isWhitespace(text.charAt(i)))
			i++;
		if (i >= n || text.charAt(i) == '(' || text.charAt(i) == ')')
		{
			at[0] = i;
			return null;
		}
		int start = i;
		if (text.charAt(i) == '"')
		{
			start = ++i;
			while (i < n && text.charAt(i) != '"' && text.charAt(i) != '\n')
				i++;
			at[0] = Math.min(n, i + 1);
			return text.substring(start, i);
		}
		while (i < n && ! Character.isWhitespace(text.charAt(i)) && text.charAt(i) != '(' && text.charAt(i) != ')')
			i++;
		at[0] = i;
		return text.substring(start, i);
	}

	/** The attributes of the table, parents before their children. */
	static List<DwpItemAttribute> attributes(DwpTable table)
	{
		List<DwpItemAttribute> all = new ArrayList<>();
		for (Attribute child : table.getDwpElements().getChildren())
			collect((DwpItemAttribute) child, all);
		return all;
	}

	private static void collect(DwpItemAttribute attribute, List<DwpItemAttribute> all)
	{
		all.add(attribute);
		for (Attribute child : attribute.getChildren())
			collect((DwpItemAttribute) child, all);
	}

	/** The keyword of an item that becomes this kind of attribute, such as Set for DwpSetAttribute. */
	static String keywordOf(DwpItemAttribute attribute)
	{
		String name = attribute.getClass().getSimpleName();
		name = name.substring("Dwp".length(), name.length() - "Attribute".length());
		return name.endsWith("Property") ? "Property" : name;
	}

	/** Where in the text each attribute of the table is; attributes that were not found are left out. */
	static Map<DwpItemAttribute, Span> locate(DwpTable table, String text)
	{
		List<TextItem> items = scan(text);
		Map<DwpItemAttribute, Span> spans = new IdentityHashMap<>();
		int next = 0;
		for (DwpItemAttribute attribute : attributes(table))
		{
			String keyword = keywordOf(attribute);
			Object[] args = attribute.getArgs();
			String first = (args.length > 0) ? String.valueOf(args[0]) : null;
			for (int k = next; k < items.size(); k++)
			{
				TextItem item = items.get(k);
				if (keyword.equals(item.keyword()) && (first == null || item.first() == null || first.equals(item.first())))
				{
					spans.put(attribute, new Span(item.start(), item.end()));
					next = k + 1;
					break;
				}
			}
		}
		return spans;
	}

	/** The text of an attribute for the tree: its keyword, tags and arguments as in the workprint. */
	static String labelOf(DwpItemAttribute attribute)
	{
		StringBuilder label = new StringBuilder(keywordOf(attribute));
		for (String tag : attribute.getTags())
			label.append(" +").append(tag);
		Object[] args = attribute.getArgs();
		for (int k = 0; k < args.length - 1; k++)	// The last is the read-only flag.
			label.append(' ').append(args[k] instanceof Object[] array ? Arrays.deepToString(array) : String.valueOf(args[k]));
		return label.length() > 100 ? label.substring(0, 100) + "..." : label.toString();
	}
}
