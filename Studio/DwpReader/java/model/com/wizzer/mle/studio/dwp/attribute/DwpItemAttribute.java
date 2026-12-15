package com.wizzer.mle.studio.dwp.attribute;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.wizzer.mle.studio.framework.attribute.Attribute;

/**
 * Test stand-in for the Studio's DwpItemAttribute. The classes below it
 * record the arguments that the native table builder passes to their
 * constructors, so that tests can see them.
 */
public class DwpItemAttribute extends Attribute
{
	private final List<String> m_tags = new ArrayList<>();
	protected Object[] m_args = {};

	public boolean addTag(String tag)
	{
		return m_tags.add(tag);
	}

	public List<String> getTags()
	{
		return m_tags;
	}

	public Object[] getArgs()
	{
		return m_args;
	}

	/** This attribute and its children as text, one line each. */
	public String describe(int depth)
	{
		StringBuilder text = new StringBuilder("  ".repeat(depth));
		text.append(getClass().getSimpleName()).append(Arrays.deepToString(m_args));
		if (! m_tags.isEmpty())
			text.append(" +").append(String.join(" +", m_tags));
		text.append('\n');
		for (var child : getChildren())
			text.append(((DwpItemAttribute) child).describe(depth + 1));
		return text.toString();
	}
}
