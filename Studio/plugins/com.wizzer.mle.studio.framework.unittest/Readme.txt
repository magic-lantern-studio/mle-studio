This plugin consists of JUnit tests for the Magic Lantern Studio com.wizzer.mle.studio.framework
plugin. Currently there are nine tests, in the package com.wizzer.mle.studio.framework.unittest:

StringCellEditorTest          - test for the StringCellEditor
NumberCellEditorTest          - test for the NumberCellEditor
ChoiceCellEditorTest          - test for the ChoiceCellEditor
FileCellEditorTest            - test for the FileCellEditor
AttributeTreeCellEditorTest   - test for the AttributeTreeCellEditor, which picks the cell editor
                                for the type of an Attribute
AttributeTreeTest             - test for the AttributeTreeViewer
ConsoleTest                   - test for the Console
PluginFrameTest               - test for the PluginFrame
SingleTablePluginFrameTest    - test for the SingleTablePluginFrame

These are JUnit 3 tests (they extend junit.framework.TestCase) and each has one test method. The
tests are interactive. They contain no assertions: each one opens a window (SWT/JFace) with the
component under test, and the test ends when the window is closed. A run is a pass if the window
opens and works as expected, and a fail only if an exception is thrown. The tests are not meant to
run unattended, for example in continuous integration, because they need a display and a person.

To execute a test from Eclipse:

1. Import the com.wizzer.mle.studio.framework and com.wizzer.mle.studio.framework.unittest
   projects into the workspace. The unit test project requires the framework project.
2. In the Package Explorer, select a test class, for example StringCellEditorTest.
3. Choose Run > Run As > JUnit Test.
4. Eclipse creates a JUnit run configuration for the class. To change it, choose Run > Run
   Configurations, then select the configuration under JUnit. The Test tab shows the project, the
   test class and the test runner. Leave the runner as JUnit 3 if Eclipse offers it, or JUnit 4 or
   later with the vintage engine, which runs TestCase classes.
5. Interact with the window. Close the window to finish the test, and look at the JUnit view for
   the result.

Notes on running the tests:

* Running as a JUnit Test or as a JUnit Plug-in Test. A plain JUnit Test does not start the
  framework plugin, so FrameworkPlugin.getDefault() is null and the attribute tree falls back to
  the core cell editors (string, number, choice and file). A JUnit Plug-in Test (Run > Run As >
  JUnit Plug-in Test) starts the plugin, and the cell editors and the context menu handlers that
  the plugins register through the com.wizzer.mle.studio.framework.attributes extension point are
  loaded. Use a plain JUnit Test for the cell editor tests, and try both for AttributeTreeTest,
  PluginFrameTest and SingleTablePluginFrameTest.
* ConsoleTest cannot be closed by the user, because the Console window overrides the shell close
  event on behalf of the plugin framework. Stop the test from Eclipse with the Terminate button
  of the Console or Debug view.
* With JDK 24 or later, SWT loads its native libraries and the JVM can print a warning that a
  restricted method has been called. To avoid the warning, add this VM argument on the Arguments
  tab of the run configuration:

  --enable-native-access=ALL-UNNAMED

* On macOS, add the VM argument -XstartOnFirstThread to the run configuration.
* The tests need a graphical display. On a machine without one, run Eclipse under a virtual
  display such as Xvfb.

Each test class also has a main() method that runs the test with junit.textui.TestRunner, so a
test can be run as a Java Application, too, if the SWT and framework jars are on the class path.
