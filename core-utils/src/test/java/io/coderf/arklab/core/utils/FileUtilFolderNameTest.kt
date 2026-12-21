package io.coderf.arklab.core.utils

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class FileUtilFolderNameTest {

    @After
    fun tearDown() {
        FileUtil.setDefaultFolderName(null)
    }

    @Test
    fun resolvePackageFolderName_usesLastSegment() {
        assertEquals("serm", FileUtil.resolvePackageFolderName("cn.com.uacs.dlap.serm"))
        assertEquals("demo", FileUtil.resolvePackageFolderName("demo"))
        assertEquals("", FileUtil.resolvePackageFolderName(" "))
    }

    @Test
    fun resolveDefaultBasePath_prefersCallerThenGlobalThenPackage() {
        FileUtil.setDefaultFolderName("uacs")
        assertEquals(
            "widget",
            FileUtil.resolveDefaultBasePath("cn.com.uacs.dlap.serm", "widget"),
        )
        assertEquals(
            "uacs",
            FileUtil.resolveDefaultBasePath("cn.com.uacs.dlap.serm", null),
        )
        FileUtil.setDefaultFolderName(null)
        assertEquals(
            "serm",
            FileUtil.resolveDefaultBasePath("cn.com.uacs.dlap.serm", "  "),
        )
    }
}
