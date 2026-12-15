package com.wizzer.mle.studio.framework.attribute;

import java.util.ArrayList;
import java.util.List;
import java.util.Observer;

/**
 * Test stand-in for the framework's Attribute. It only records the children
 * that the native table builder adds.
 */
public class Attribute
{
	private final List<Attribute> m_children = new ArrayList<>();

	public Attribute addChild(Attribute child, Observer observer)
	{
		m_children.add(child);
		return child;
	}

	public List<Attribute> getChildren()
	{
		return m_children;
	}
}
