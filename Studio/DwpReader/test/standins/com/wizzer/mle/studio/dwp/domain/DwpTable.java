package com.wizzer.mle.studio.dwp.domain;

import java.util.Observable;
import java.util.Observer;

import com.wizzer.mle.studio.framework.attribute.VariableListAttribute;

/** Test stand-in for the Studio's DwpTable: the root of what was built. */
public class DwpTable implements Observer
{
	private final VariableListAttribute m_elements = new VariableListAttribute();

	public VariableListAttribute getDwpElements()
	{
		return m_elements;
	}

	@Override
	public void update(Observable o, Object arg)
	{}
}
