package com.wizzer.mle.studio.dwp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * The tests use stand-ins for the Studio's Java classes that the native code
 * creates. These tests compare them with the real sources, so that a change in
 * the Studio does not go unnoticed: the real classes must have the
 * constructors and methods that the native code calls.
 */
public class StandInsTest
{
	private static final Path PLUGINS = Path.of(System.getProperty("studio.plugins"));
	private static final Path DWP = PLUGINS.resolve("com.wizzer.mle.studio.dwp/src/java/com/wizzer/mle/studio/dwp");
	private static final Path FRAMEWORK = PLUGINS.resolve("com.wizzer.mle.studio.framework/src/com/wizzer/mle/studio/framework");
	private static final String ATTRIBUTE = "com.wizzer.mle.studio.dwp.attribute.";

	private static String source(Path file) throws IOException
	{
		return Files.readString(file).replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\n]*", "");
	}

	private static String simpleName(String type)
	{
		type = type.trim().replaceAll("\\s+", "");
		int dot = type.lastIndexOf('.');
		return dot < 0 ? type : type.substring(dot + 1);
	}

	/** The parameter types of the public constructors of a class, as text. */
	private static TreeSet<String> realConstructors(String name) throws IOException
	{
		TreeSet<String> result = new TreeSet<>();
		Matcher m = Pattern.compile("public\\s+" + name + "\\s*\\(([^)]*)\\)").matcher(source(DWP.resolve("attribute/" + name + ".java")));
		while (m.find())
			result.add(Arrays.stream(m.group(1).split(","))
				.filter(p -> ! p.isBlank())
				.map(p -> simpleName(p.trim().replaceAll("\\s+\\w+$", "")))
				.collect(Collectors.joining(", ")));
		return result;
	}

	private static TreeSet<String> standInConstructors(Class<?> type)
	{
		TreeSet<String> result = new TreeSet<>();
		for (Constructor<?> c : type.getConstructors())
			result.add(Arrays.stream(c.getParameterTypes()).map(Class::getSimpleName).collect(Collectors.joining(", ")));
		return result;
	}

	// Every class that the native code creates has a stand-in with the same
	// constructors.
	@Test
	void everyClassHasTheConstructorsOfTheStudio() throws Exception
	{
		String native_ = Files.readString(PLUGINS.resolve("../DwpReader/common/jni/CDwpTableBuilder.cpp"));
		Matcher m = Pattern.compile("com/wizzer/mle/studio/dwp/attribute/(\\w+)\"").matcher(native_);
		TreeSet<String> names = new TreeSet<>();
		while (m.find())
			names.add(m.group(1));
		// The native code only calls addTag on this one.
		names.remove("DwpItemAttribute");
		assertTrue(names.size() >= 35, names.toString());

		for (String name : names)
		{
			Class<?> standIn = Class.forName(ATTRIBUTE + name);
			assertEquals(realConstructors(name), standInConstructors(standIn), name);
		}
	}

	// The methods that the native code calls are in the real classes.
	@Test
	void theMethodsTheNativeCodeCallsAreInTheStudio() throws IOException
	{
		List<String[]> calls = List.of(
			new String[] { "attribute/DwpItemAttribute.java", "boolean\\s+addTag\\s*\\(\\s*String\\s+\\w+\\s*\\)" },
			new String[] { "domain/DwpTable.java", "VariableListAttribute\\s+getDwpElements\\s*\\(\\s*\\)" });
		for (String[] call : calls)
			assertTrue(Pattern.compile(call[1]).matcher(source(DWP.resolve(call[0]))).find(), call[0]);

		// Both of these are in the framework, whose classes the Studio's
		// attributes extend.
		assertTrue(Pattern.compile("void\\s+setValue\\s*\\(\\s*Object\\s+\\w+\\s*\\)")
			.matcher(source(FRAMEWORK.resolve("attribute/Attribute.java"))).find(), "setValue(Object)");
		assertTrue(Pattern.compile("Attribute\\s+addChild\\s*\\(\\s*Attribute\\s+\\w+\\s*,\\s*Observer\\s+\\w+\\s*\\)")
			.matcher(source(FRAMEWORK.resolve("attribute/Attribute.java"))).find(), "addChild(Attribute, Observer)");
	}
}
