/** @defgroup MleDWPAccessJava Magic Lantern Digital Workprint Library API for Java */

/**
 * @file DwpReader.c
 * @ingroup MleDWPAccessJava
 *
 * This file implements the JNI interface for the Digital Workprint reader.
 *
 * @author Mark S. Millard
 * @created May 4, 2004
 */

// COPYRIGHT_BEGIN
//
//  Copyright (C) 2000-2007  Wizzer Works
//
//  Wizzer Works makes available all content in this file ("Content").
//  Unless otherwise indicated below, the Content is provided to you
//  under the terms and conditions of the Common Public License Version 1.0
//  ("CPL"). A copy of the CPL is available at
//
//      http://opensource.org/licenses/cpl1.0.php
//
//  For purposes of the CPL, "Program" will mean the Content.
//
//  For information concerning this Makefile, contact Mark S. Millard,
//  of Wizzer Works at msm@wizzerworks.com.
//
//  More information concerning Wizzer Works may be found at
//
//      http://www.wizzerworks.com
//
// COPYRIGHT_END

// Include system header files.
#ifdef WIN32
#include <windows.h>
#endif /* WIN32 */

// Include system header files.
#include <string>
#include <vector>

// Include JNI header files.
#include <jni.h>
#include "com_wizzer_mle_studio_dwp_DwpReader.h"

// Include Magic Lantern header files.
#include "mle/mlMalloc.h"

// Inlclude Digital Workprint header files.
#include "mle/Dwp.h"
#include "mle/DwpItem.h"
#include "mle/DwpInput.h"

// Include Reader header files.
#include "CDwpReader.h"
#include "CDwpTableBuilder.h"


// A flag indicating whether the Digital Workprint API has been initialized or not.
static MlBoolean g_dwpInitialized = FALSE;

// Initialize the Digital Workprint API.
static void initDwp()
{
	if (g_dwpInitialized == FALSE)
	{
		// Initialize the API.
		mleDwpInit();
		// Set the flag indicating that we have already done this.
		g_dwpInitialized = TRUE;
	}
}


// Get a Java string as UTF-8. JNI's own conversion gives "modified" UTF-8,
// which does not name files with characters outside the basic plane.
static bool getUtf8(JNIEnv *env, jstring str, std::string &result)
{
	jclass stringClass = (*env).GetObjectClass(str);
	jmethodID getBytes = (*env).GetMethodID(stringClass, "getBytes", "(Ljava/lang/String;)[B");
	(*env).DeleteLocalRef(stringClass);
	if (getBytes == NULL)
		return false;
	jstring charset = (*env).NewStringUTF("UTF-8");
	if (charset == NULL)
		return false;
	jbyteArray bytes = (jbyteArray) (*env).CallObjectMethod(str, getBytes, charset);
	bool failed = (*env).ExceptionCheck();
	(*env).DeleteLocalRef(charset);
	if (failed)
		return false;
	result.resize((*env).GetArrayLength(bytes));
	(*env).GetByteArrayRegion(bytes, 0, (jsize) result.size(), (jbyte *) &result[0]);
	(*env).DeleteLocalRef(bytes);
	return true;
}


/*
 * Class:     com_wizzer_mle_studio_dwp_DwpReader
 * Method:    buildTableFromNativeDwp
 * Signature: (Ljava/lang/String;)Lcom/wizzer/mle/studio/dwp/domain/DwpTable;
 */
JNIEXPORT jobject JNICALL
Java_com_wizzer_mle_studio_dwp_DwpReader_buildTableFromNativeDwp(JNIEnv *env, jobject obj, jstring filename)
{
	jobject dwpTable = NULL;

	// Retrieve the filename.
	std::string dwpFilename;
	if ((filename == NULL) || ! getUtf8(env, filename, dwpFilename))
		return NULL;

	// Initialize the Digital Workprint API.
	initDwp();

	// Read the Digital Workprint.
	CDwpReader reader;
	reader.setFilename(&dwpFilename[0]);
	if (reader.read(FALSE))
	{
		// Generate a DwpTable to return to the calling Java class.
		// The builder frees its own references, including the one to the table,
		// so the caller gets one of its own.
		CDwpTableBuilder builder(env,reader.getRoot());
		jobject table = builder.run();
		if (table != NULL)
			dwpTable = (*env).NewLocalRef(table);
	}

	// Clean up.
	fflush(stdout);
	fflush(stderr);

	return dwpTable;
}

/*
 * Class:     com_wizzer_mle_studio_dwp_DwpReader
 * Method:    buildArrayFromNativeDwp
 * Signature: (Ljava/lang/String;)[B
 */
JNIEXPORT jbyteArray JNICALL
Java_com_wizzer_mle_studio_dwp_DwpReader_buildArrayFromNativeDwp(JNIEnv *env, jobject obj, jstring filename)
{
	jbyteArray retValue = NULL;

	// Retrieve the filename.
	std::string dwpFilename;
	if ((filename == NULL) || ! getUtf8(env, filename, dwpFilename))
		return NULL;

	// Initialize the Digital Workprint API.
	initDwp();

	// Read the Digital Workprint.
	CDwpReader reader;
	reader.setFilename(&dwpFilename[0]);
	if (reader.read(FALSE))
	{
		// Retrieve the contents of the Digital Workprint into a buffer.
		char *buffer = NULL;
		int size = 0;
		if (reader.getContents(&buffer, &size))
		{
			retValue = (*env).NewByteArray(size);
			// NULL means that an exception was thrown.
			if (retValue != NULL)
				(*env).SetByteArrayRegion(retValue,0,size,(jbyte *)buffer);
		}
		mlFree(buffer);
	}

	// Clean up.
	fflush(stdout);
	fflush(stderr);

	return retValue;
}

/*
 * Class:     com_wizzer_mle_studio_dwp_DwpReader
 * Method:    buildTableFromNativeData
 * Signature: ([B)Lcom/wizzer/mle/studio/dwp/domain/DwpTable;
 */
JNIEXPORT jobject JNICALL
Java_com_wizzer_mle_studio_dwp_DwpReader_buildTableFromNativeData(JNIEnv *env, jobject obj, jbyteArray data)
{
	jobject dwpTable = NULL;

	if (data == NULL)
		return NULL;

	// Copy the array, with room for the terminator that the parser needs.
	jsize numBytes = (*env).GetArrayLength(data);
	std::vector<char> buffer(numBytes + 1, '\0');
	(*env).GetByteArrayRegion(data, 0, numBytes, (jbyte *) buffer.data());

	// Initialize the Digital Workprint API.
	initDwp();

	// Read the Digital Workprint.
	CDwpReader reader;
	reader.setBuffer(buffer.data());
	if (reader.read(FALSE))
	{
		// Generate a DwpTable to return to the calling Java class.
		// The builder frees its own references, including the one to the table,
		// so the caller gets one of its own.
		CDwpTableBuilder builder(env,reader.getRoot());
		jobject table = builder.run();
		if (table != NULL)
			dwpTable = (*env).NewLocalRef(table);
	}

	// Clean up.
	fflush(stdout);
	fflush(stderr);

	return dwpTable;
}
