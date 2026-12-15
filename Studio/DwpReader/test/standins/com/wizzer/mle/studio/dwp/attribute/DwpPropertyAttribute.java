package com.wizzer.mle.studio.dwp.attribute;

/** Test stand-in for the Studio's DwpPropertyAttribute. */
public class DwpPropertyAttribute extends DwpItemAttribute
{
	protected DwpPropertyAttribute(String name, String type, Object value, boolean isReadOnly)
	{
		m_args = new Object[] { name, type, value, isReadOnly };
	}
}
