package com.wizzer.mle.studio.dwp.attribute;

/** Test stand-in for the Studio's DwpMediaAttribute. */
public class DwpMediaAttribute extends DwpItemAttribute
{
	public DwpMediaAttribute(Integer flags, String label, String url, boolean isReadOnly)
	{
		m_args = new Object[] { flags, label, url, isReadOnly };
	}
}
