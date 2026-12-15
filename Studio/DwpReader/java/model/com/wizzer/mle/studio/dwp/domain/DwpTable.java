package com.wizzer.mle.studio.dwp.domain;

import java.util.Observable;
import java.util.Observer;
import java.util.stream.Collectors;

import com.wizzer.mle.studio.dwp.attribute.DwpItemAttribute;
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

	/** The whole table as text, one line per attribute, indented by depth. */
	public String describe()
	{
		return m_elements.getChildren().stream()
			.map(a -> ((DwpItemAttribute) a).describe(0))
			.collect(Collectors.joining());
	}
}
