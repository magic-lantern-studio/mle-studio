package com.wizzer.mle.studio.dwp.attribute;

import java.util.ArrayList;
import java.util.List;

import com.wizzer.mle.studio.framework.attribute.Attribute;

/** Test stand-in for the Studio's DwpItemAttribute. */
public class DwpItemAttribute extends Attribute
{
	private final List<String> m_tags = new ArrayList<>();

	public boolean addTag(String tag)
	{
		return m_tags.add(tag);
	}

	public List<String> getTags()
	{
		return m_tags;
	}
}
