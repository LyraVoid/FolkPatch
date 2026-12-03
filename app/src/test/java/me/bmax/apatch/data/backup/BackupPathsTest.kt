package me.bmax.apatch.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupPathsTest {

    @Test
    fun metaPathsReplaceTheExtension() {
        assertEquals(
            "boot/boot-stock-abc.meta.json",
            BackupPaths.metaPathOf("boot/boot-stock-abc.img"),
        )
        assertEquals(
            "modules/demo/demo-installer-1.0-1-20260101_000000.meta.json",
            BackupPaths.metaPathOf("modules/demo/demo-installer-1.0-1-20260101_000000.zip"),
        )
        assertNull(BackupPaths.metaPathOf("manifest.json"))
    }

    @Test
    fun moduleArchivesCarryTheirOriginMarker() {
        val installer = BackupPaths.parse("modules/demo/demo-installer-1.0-1-20260101_000000.zip")
        assertNotNull(installer)
        assertEquals(BackupKind.MODULE, installer!!.kind)
        assertEquals("demo", installer.moduleId)
        assertEquals(MODULE_MARKER_INSTALLER, installer.marker)
        assertEquals(BackupOrigin.ARCHIVED_INSTALLER, installer.source)

        val snapshot = BackupPaths.parse("modules/demo/demo-snapshot-1.0-1-20260101_000000.zip")
        assertEquals(MODULE_MARKER_SNAPSHOT, snapshot!!.marker)
        assertEquals(BackupOrigin.SNAPSHOT, snapshot.source)
    }

    @Test
    fun bootImagesDecodePartitionMarkerAndSha1() {
        val entry = BackupPaths.parse("boot/init_boot-stock-deadbeef.img")
        assertNotNull(entry)
        assertEquals(BackupKind.BOOT, entry!!.kind)
        assertEquals("init_boot", entry.id)
        assertEquals(BOOT_MARKER_STOCK, entry.marker)

        assertEquals("vendor_boot", BackupPaths.partitionOf("vendor_boot-current-cafe.img"))
        assertEquals(BOOT_MARKER_CURRENT, BackupPaths.markerOf("vendor_boot-current-cafe.img"))
        assertEquals("cafe", BackupPaths.bootSha1Of("vendor_boot-current-cafe.img"))
    }

    @Test
    fun unrelatedImagesAreNotBootCaptures() {
        assertNull(BackupPaths.parse("boot/logo.img"))
        assertNull(BackupPaths.bootImageParts("Boot-stock-abc.img"))
    }

    @Test
    fun sidecarsAndForeignPathsAreIgnored() {
        assertNull(BackupPaths.parse("boot/boot-stock-abc.meta.json"))
        assertNull(BackupPaths.parse("manifest.json"))
        assertNull(BackupPaths.parse("elsewhere/file.zip"))
        assertTrue(BackupPaths.isMeta("modules/demo/x.meta.json"))
    }
}
