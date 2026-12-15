package com.wizzer.mle.studio.dwp.attribute;

/** Test stand-in for the Studio's DwpNameTypeAttribute. */
public class DwpNameTypeAttribute extends DwpItemAttribute
{
	public DwpNameTypeAttribute(String name, String type, boolean isReadOnly)
	{
		m_args = new Object[] { name, type, isReadOnly };
	}
}
