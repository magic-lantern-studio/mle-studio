package com.wizzer.mle.studio.dwp;

import static com.wizzer.mle.studio.dwp.TableSupport.describeBothWays;
import static com.wizzer.mle.studio.dwp.TableSupport.workprint;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.wizzer.mle.studio.dwp.attribute.DwpFloatArrayPropertyAttribute;
import com.wizzer.mle.studio.dwp.attribute.DwpIntArrayPropertyAttribute;
import com.wizzer.mle.studio.dwp.domain.DwpTable;

/**
 * Tests of the table that the native code builds. Each workprint is read from
 * a file and from its bytes, and the two tables must be the same.
 */
public class DwpTableTest
{
	@TempDir
	Path m_dir;

	private static final String A = "com.wizzer.mle.studio.dwp.attribute.";

	// T1: each item type the builder handles, one at a time, with the
	// arguments of the constructor that the native code calls.
	@ParameterizedTest(name = "{0}")
	@CsvSource(delimiter = '|', textBlock = """
		( Include a.wpf )                         | DwpIncludeAttribute[a.wpf, false]
		( HeaderFile mle/a.h )                    | DwpHeaderFileAttribute[mle/a.h, false]
		( SourceFile a.cxx )                      | DwpSourceFileAttribute[a.cxx, false]
		( Package a.b )                           | DwpPackageAttribute[a.b, false]
		( DSOFile a.so )                          | DwpDSOFileAttribute[a.so, false]
		( StageDef S1 )                           | DwpStageDefAttribute[S1, false]
		( ActorDef A1 )                           | DwpActorDefAttribute[A1, false]
		( RoleDef R1 )                            | DwpRoleDefAttribute[R1, false]
		( SetDef SD1 )                            | DwpSetDefAttribute[SD1, false]
		( Set s1 MySet )                          | DwpSetAttribute[s1, MySet, false]
		( Group g1 MyGroup )                      | DwpGroupAttribute[g1, MyGroup, false]
		( GroupRef gr1 )                          | DwpGroupRefAttribute[gr1, false]
		( Actor a1 MyActor )                      | DwpActorAttribute[a1, MyActor, false]
		( RoleBinding BRole set1 )                | DwpRoleBindingAttribute[BRole, set1, false]
		( RoleAttachment actor0 actor1 )          | DwpRoleAttachmentAttribute[actor0, actor1, false]
		( RoleSetMapping BRole SetX )             | DwpRoleSetMappingAttribute[BRole, SetX, false]
		( PropertyDef x int )                     | DwpPropertyDefAttribute[x, int, false]
		( MediaRef m1 MyMediaRef )                | DwpMediaRefAttribute[m1, MyMediaRef, false]
		( MediaRefSource 1 )                      | DwpMediaRefSourceAttribute[1, false]
		( MediaRefTarget 2 )                      | DwpMediaRefTargetAttribute[2, false]
		( Media 0 geometry ../media/teapot.dat )  | DwpMediaAttribute[0, geometry, ../media/teapot.dat, false]
		( MediaRefClass MyMediaRef MyProp )       | DwpMediaRefClassAttribute[MyMediaRef, MyProp, false]
		( Stage st1 MyStage )                     | DwpStageAttribute[st1, MyStage, false]
		( Scene sc1 MyScene )                     | DwpSceneAttribute[sc1, MyScene, false]
		( Boot b1 )                               | DwpBootAttribute[b1, false]
		""")
	void anItemBecomesItsAttribute(String item, String expected) throws IOException
	{
		assertEquals(expected + "\n", describeBothWays(m_dir, workprint(item)));
	}

	// T2: each of the 11 property data types, with its value.
	@ParameterizedTest(name = "{0}")
	@CsvSource(delimiter = '|', textBlock = """
		( Property p int 10 )                  | DwpIntPropertyAttribute[p, int, 10, false]
		( Property p int "-7" )                | DwpIntPropertyAttribute[p, int, -7, false]
		( Property p float 0.25 )              | DwpFloatPropertyAttribute[p, float, 0.25, false]
		( Property p string "Test value" )     | DwpStringPropertyAttribute[p, string, Test value, false]
		( Property p MlScalar 1.5 )            | DwpScalarPropertyAttribute[p, MlScalar, 1.5, false]
		( Property p MlVector2 1 2 )           | DwpVector2PropertyAttribute[p, MlVector2, [1.0, 2.0], false]
		( Property p MlVector3 1 2 3 )         | DwpVector3PropertyAttribute[p, MlVector3, [1.0, 2.0, 3.0], false]
		( Property p MlVector4 1 2 3 4 )       | DwpVector4PropertyAttribute[p, MlVector4, [1.0, 2.0, 3.0, 4.0], false]
		( Property p IntArray [ 1, 2, 3 ] )    | DwpIntArrayPropertyAttribute[p, IntArray, [1, 2, 3], false]
		( Property p FloatArray [ 1.5, 2.5 ] ) | DwpFloatArrayPropertyAttribute[p, FloatArray, [1.5, 2.5], false]
		( Property p MlRotation 0 0 0 1 )      | DwpRotationPropertyAttribute[p, MlRotation, [0.0, 0.0, 0.0, 1.0], false]
		( Property p MlTransform 1 0 0 0 1 0 0 0 1 4 5 6 ) | DwpTransformPropertyAttribute[p, MlTransform, [[1.0, 0.0, 0.0], [0.0, 1.0, 0.0], [0.0, 0.0, 1.0], [4.0, 5.0, 6.0]], false]
		""")
	void aPropertyKeepsItsValue(String property, String expected) throws IOException
	{
		assertEquals(expected + "\n", describeBothWays(m_dir, workprint(property)));
	}

	// T3: nesting, order and tags.
	@Test
	void childrenStayUnderTheirParentsInOrder() throws IOException
	{
		String table = describeBothWays(m_dir, workprint("""
			( ActorDef MyActor
			  ( HeaderFile MyActor.h )
			  ( PropertyDef x int )
			  ( PropertyDef y int )
			  ( RoleBinding BRenderRole NoSet )
			)
			( Group g0 MlGroup
			  ( Actor a0 MyActor
			    ( Property x int 10 )
			  )
			  ( Actor a1 MyActor )
			)"""));

		assertEquals("""
			DwpActorDefAttribute[MyActor, false]
			  DwpHeaderFileAttribute[MyActor.h, false]
			  DwpPropertyDefAttribute[x, int, false]
			  DwpPropertyDefAttribute[y, int, false]
			  DwpRoleBindingAttribute[BRenderRole, NoSet, false]
			DwpGroupAttribute[g0, MlGroup, false]
			  DwpActorAttribute[a0, MyActor, false]
			    DwpIntPropertyAttribute[x, int, 10, false]
			  DwpActorAttribute[a1, MyActor, false]
			""", table);
	}

	@Test
	void tagsAreKeptInOrder() throws IOException
	{
		assertEquals("DwpSetAttribute[s1, MySet, false] +win32 +linux\n",
			describeBothWays(m_dir, workprint("( Set +win32 +linux s1 MySet )")));
	}

	@Test
	void deepAndWideWorkprintsKeepTheirShape() throws IOException
	{
		int depth = 100, width = 300;
		String deep = IntStream.range(0, depth).mapToObj(i -> "( Group g" + i + " MyGroup ").collect(Collectors.joining())
			+ ")".repeat(depth);
		String wide = IntStream.range(0, width).mapToObj(i -> "( Set s" + i + " MySet )").collect(Collectors.joining("\n"));

		String table = describeBothWays(m_dir, workprint(deep));
		assertEquals(depth, table.lines().count());
		assertTrue(table.lines().skip(depth - 1).findFirst().get().startsWith("  ".repeat(depth - 1) + "DwpGroupAttribute[g" + (depth - 1)));

		String[] sets = describeBothWays(m_dir, workprint(wide)).split("\n");
		assertEquals(width, sets.length);
		for (int i = 0; i < width; i++)
			assertEquals("DwpSetAttribute[s" + i + ", MySet, false]", sets[i]);
	}

	// T5: arrays of no and of many elements.
	@ParameterizedTest
	@CsvSource({ "0", "1", "10000", "100000" })
	void arraysOfAnyLengthKeepTheirElements(int length) throws IOException
	{
		String ints = IntStream.range(0, length).mapToObj(Integer::toString).collect(Collectors.joining(", "));
		String floats = IntStream.range(0, length).mapToObj(i -> i + ".5").collect(Collectors.joining(", "));
		String text = workprint("( Property i IntArray [ " + ints + " ] )\n( Property f FloatArray [ " + floats + " ] )");
		DwpTable table = TableSupport.byData(text.getBytes(StandardCharsets.UTF_8));

		var attrs = table.getDwpElements().getChildren();
		assertEquals(2, attrs.size());
		Integer[] i = (Integer[]) assertInstanceOf(DwpIntArrayPropertyAttribute.class, attrs.get(0)).getArgs()[2];
		Float[] f = (Float[]) assertInstanceOf(DwpFloatArrayPropertyAttribute.class, attrs.get(1)).getArgs()[2];
		assertEquals(length, i.length);
		assertEquals(length, f.length);
		for (int k = 0; k < length; k += Math.max(1, length / 100))
		{
			assertEquals(k, i[k]);
			assertEquals(k + 0.5f, f[k]);
		}
	}

	// T6: an item that the builder has no attribute for is left out. These
	// are the kinds that the library reads but the builder does not handle.
	@Test
	void anItemWithoutAnAttributeIsLeftOut() throws IOException
	{
		String table = describeBothWays(m_dir, workprint("""
			( Property p MediaRef teapot )
			( bleah more random stuff )
			( ActorSet as1 )
			( ActorTemplate t1 MyActor )
			( Set s2 MySet )"""));

		assertEquals("DwpSetAttribute[s2, MySet, false]\n", table);
	}

	// T6: what is inside such an item. The children of a kind that the library
	// reads are kept; an unknown item is read by the library as one item, and
	// its children are not.
	@Test
	void whatIsInsideAnItemWithoutAnAttribute() throws IOException
	{
		String table = describeBothWays(m_dir, workprint("""
			( ActorTemplate t1 MyActor ( Set s1 MySet ) )
			( bleah ( Set s2 MySet ) )"""));

		assertEquals("DwpSetAttribute[s1, MySet, false]\n", table);
	}
}
