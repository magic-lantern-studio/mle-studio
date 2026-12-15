package com.wizzer.mle.studio.dwp.attribute;

/** Test stand-in for the Studio's DwpNameAttribute. */
public class DwpNameAttribute extends DwpItemAttribute
{
	public DwpNameAttribute(String name, boolean isReadOnly)
	{
		m_args = new Object[] { name, isReadOnly };
	}

	/** DSOFile sets its name this way. */
	public void setValue(Object value)
	{
		m_args = new Object[] { value, m_args[1] };
	}
}
