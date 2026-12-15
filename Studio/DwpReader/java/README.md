# Digital Workprint Viewer

A Swing tool that reads a Magic Lantern Digital Workprint with `DwpReader`. It needs no Eclipse.

The items of the workprint are in a tree on the left, and the workprint is in a text editor on the right. Selecting an item in the tree highlights it in the text and scrolls to it. The tree is read again from the text a moment after the text changes. The tree labels do not show the tags of the items; the text always shows the workprint as it was opened, with its tags.

* **File**: Open, Save, Save As, Close and Exit.
* **Edit**: Find and Find and Replace, each in a dialog, and Filter on Tag. Find Next selects the matching item in the tree as well as in the text.
* **About**: the Wizzer Works copyright.

Filter on Tag asks for a tag, and limits the tree to the items that have it, with everything inside them and the items that lead to them. The text still shows the whole workprint. Leave the tag empty to show every item again.

The status panel at the bottom of the window gives the number of items, and, while a filter is on, the tag and how many items are shown.

## Build and run

You need a JDK 17 or later, CMake, and the Digital Workprint, math and utility libraries installed in `$MLE_ROOT`.

```
export JAVA_HOME=/path/to/jdk
export MLE_ROOT=/path/to/MagicLantern
cmake -S . -B build -DCMAKE_BUILD_TYPE=Release
cmake --build build
cmake --build build --target run
```

To open a workprint at the start, configure with `-DDWP_FILE=<file>`. To run without CMake, put `build/lib` on the library path:

```
java -Djava.library.path=build/lib -jar build/DwpViewer.jar [file]
```

## Notes

* The tree is built from the text, so the files named by `Include` items are not read into the tree.
* `DwpReader` reports workprint errors, such as an include that cannot be opened, on the console, not in the window.
* The classes that the native code creates for the table are small classes of the viewer, in `model`, standing in for the Studio's own, so that no Eclipse jars are needed. They are a copy of the stand-ins of the DwpReader tests, and the two are kept separately.
