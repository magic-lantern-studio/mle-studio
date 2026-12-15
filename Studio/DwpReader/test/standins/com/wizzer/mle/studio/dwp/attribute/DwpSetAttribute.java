package com.wizzer.mle.studio.dwp.attribute;

/** Test stand-in for the Studio's DwpSetAttribute. */
public class DwpSetAttribute extends DwpItemAttribute
{
	public final String name;
	public final String type;

	public DwpSetAttribute(String name, String type, boolean isReadOnly)
	{
		this.name = name;
		this.type = type;
	}
}
