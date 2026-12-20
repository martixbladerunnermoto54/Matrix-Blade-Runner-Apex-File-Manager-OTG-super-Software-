package com.example

import com.example.data.AdaptiveNavAndFeatureCodec
import com.example.data.AppMode
import com.example.data.FeatureId
import com.example.data.StudioModuleId
import com.example.data.disk.DiskCapabilityEvaluator
import com.example.data.disk.DiskFilesystemSignatureDetector
import com.example.data.disk.DiskFilesystemTarget
import com.example.data.disk.DiskPartitionRegion
import com.example.data.disk.FormatAccessLevel
import com.example.data.disk.FormatPlanRequest
import com.example.data.image.ImageEditRecipe
import com.example.data.image.ImageFilterPreset
import com.example.data.image.ImageRecipeMath
import com.example.data.media.MediaTrimBounds
import com.example.data.office.OfficeDocDraft
import com.example.data.office.OfficeStudioExporter
import com.example.data.office.SpreadsheetFormulaEvaluator
import com.example.data.office.StudioSpreadsheetDraft
import com.example.data.paperkite.PaperKiteParser
import com.example.data.pdf.PdfPagePlanItem
import com.example.data.pdf.PdfStudioPlanner
import com.example.data.security.AdvancedSecurityToolkit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class Phase22AllInOneEcosystemTest {

    // --- 1. Feature Control & Adaptive Navigation ---

    @Test
    fun featureControl_has19TogglesAnd13Modules() {
        assertEquals(19, FeatureId.entries.size)
        assertEquals(13, StudioModuleId.entries.size)
    }

    @Test
    fun adaptiveNav_resolvesBottomTabsWithHomeGuaranteeAndExperimentalOptIn() {
        assertFalse(
            AdaptiveNavAndFeatureCodec.isFeatureEnabled(
                FeatureId.EXPERIMENTAL_FEATURES,
                disabledFeatureKeys = emptySet(),
                enabledExperimentalKeys = emptySet()
            )
        )
        assertTrue(
            AdaptiveNavAndFeatureCodec.isFeatureEnabled(
                FeatureId.EXPERIMENTAL_FEATURES,
                disabledFeatureKeys = emptySet(),
                enabledExperimentalKeys = setOf(FeatureId.EXPERIMENTAL_FEATURES.storageKey)
            )
        )
        val resolved = AdaptiveNavAndFeatureCodec.resolveBottomNavTabs(
            mode = AppMode.ADVANCED,
            customTabs = listOf(StudioModuleId.PDF_STUDIO, StudioModuleId.DISK_STUDIO, StudioModuleId.IMAGE_STUDIO, StudioModuleId.OFFICE, StudioModuleId.SETTINGS),
            disabledFeatureKeys = setOf(FeatureId.PDF_STUDIO.storageKey),
            enabledExperimentalKeys = emptySet(),
            maxTabs = 5
        )
        assertTrue(StudioModuleId.HOME in resolved)
        assertFalse(StudioModuleId.PDF_STUDIO in resolved)
        assertTrue(resolved.size in 3..5)

        val moved = AdaptiveNavAndFeatureCodec.reorderMove(
            listOf(StudioModuleId.HOME, StudioModuleId.FILES, StudioModuleId.STORAGE),
            index = 2,
            delta = -1
        )
        assertEquals(listOf(StudioModuleId.HOME, StudioModuleId.STORAGE, StudioModuleId.FILES), moved)
    }

    // --- 2. Disk Studio Engine (11 Filesystems + Honest Verdicts) ---

    @Test
    fun diskSignatureDetector_identifiesAll11FilesystemTargets() {
        assertEquals(11, DiskFilesystemTarget.entries.size)

        // FAT32
        val fat32 = ByteArray(512).apply { "FAT32".toByteArray().copyInto(this, 82) }
        assertEquals(DiskFilesystemTarget.FAT32, DiskFilesystemSignatureDetector.identifyFromSuperblock(fat32))

        // exFAT
        val exfat = ByteArray(512).apply { "EXFAT   ".toByteArray().copyInto(this, 3) }
        assertEquals(DiskFilesystemTarget.EXFAT, DiskFilesystemSignatureDetector.identifyFromSuperblock(exfat))

        // NTFS
        val ntfs = ByteArray(512).apply { "NTFS    ".toByteArray().copyInto(this, 3) }
        assertEquals(DiskFilesystemTarget.NTFS, DiskFilesystemSignatureDetector.identifyFromSuperblock(ntfs))

        // ext2 / ext3 / ext4
        fun extBuf(compat: Int, incompat: Int): ByteArray = ByteArray(1200).apply {
            this[1024 + 0x38] = 0x53.toByte()
            this[1024 + 0x39] = 0xEF.toByte()
            this[1024 + 0x5C] = (compat and 0xFF).toByte()
            this[1024 + 0x60] = (incompat and 0xFF).toByte()
        }
        assertEquals(DiskFilesystemTarget.EXT2, DiskFilesystemSignatureDetector.identifyFromSuperblock(extBuf(0, 0)))
        assertEquals(DiskFilesystemTarget.EXT3, DiskFilesystemSignatureDetector.identifyFromSuperblock(extBuf(0x04, 0)))
        assertEquals(DiskFilesystemTarget.EXT4, DiskFilesystemSignatureDetector.identifyFromSuperblock(extBuf(0x04, 0x40)))

        // F2FS (0xF2F52010 LE at offset 1024)
        val f2fs = ByteArray(1100).apply {
            this[1024] = 0x10.toByte()
            this[1025] = 0x20.toByte()
            this[1026] = 0xF5.toByte()
            this[1027] = 0xF2.toByte()
        }
        assertEquals(DiskFilesystemTarget.F2FS, DiskFilesystemSignatureDetector.identifyFromSuperblock(f2fs))

        // Btrfs ("_BHRfS_M" at 0x10040)
        val btrfs = ByteArray(0x10050).apply { "_BHRfS_M".toByteArray().copyInto(this, 0x10040) }
        assertEquals(DiskFilesystemTarget.BTRFS, DiskFilesystemSignatureDetector.identifyFromSuperblock(btrfs))

        // XFS ("XFSB" at 0)
        val xfs = ByteArray(512).apply { "XFSB".toByteArray().copyInto(this, 0) }
        assertEquals(DiskFilesystemTarget.XFS, DiskFilesystemSignatureDetector.identifyFromSuperblock(xfs))

        // APFS ("NXSB" at 32)
        val apfs = ByteArray(512).apply { "NXSB".toByteArray().copyInto(this, 32) }
        assertEquals(DiskFilesystemTarget.APFS, DiskFilesystemSignatureDetector.identifyFromSuperblock(apfs))

        // HFS+ ("H+" BE at 1024)
        val hfs = ByteArray(1100).apply {
            this[1024] = 0x48.toByte()
            this[1025] = 0x2B.toByte()
        }
        assertEquals(DiskFilesystemTarget.HFS_PLUS, DiskFilesystemSignatureDetector.identifyFromSuperblock(hfs))
    }

    @Test
    fun diskCapabilityEvaluator_enforcesHonestUnprivilegedVerdictsAndGaps() {
        val internal = DiskCapabilityEvaluator.evaluateFormatCapability(
            target = DiskFilesystemTarget.FAT32,
            isInternalStorage = true,
            hasDirectUsbBlockWrite = true,
            hasSafOnly = false
        )
        assertFalse(internal.canExecuteInApp)

        val directFat = DiskCapabilityEvaluator.evaluateFormatCapability(
            target = DiskFilesystemTarget.FAT32,
            isInternalStorage = false,
            hasDirectUsbBlockWrite = true,
            hasSafOnly = false
        )
        assertEquals(FormatAccessLevel.OS_SYSTEM_SETTINGS_REQUIRED, directFat.accessLevel)
        assertFalse(directFat.canExecuteInApp)

        val ntfs = DiskCapabilityEvaluator.evaluateFormatCapability(
            target = DiskFilesystemTarget.NTFS,
            isInternalStorage = false,
            hasDirectUsbBlockWrite = true,
            hasSafOnly = false
        )
        assertFalse(ntfs.canExecuteInApp)

        val plan = DiskCapabilityEvaluator.validateFormatPlan(
            FormatPlanRequest(
                deviceId = "usb0",
                deviceLabel = "Flash Drive",
                capacityBytes = 64L * 1024 * 1024 * 1024,
                target = DiskFilesystemTarget.FAT32,
                volumeLabel = "BR*OTG:DRIVE?",
                clusterSizeKb = 32,
                isQuickFormat = true,
                isInternalStorage = false,
                hasDirectUsbBlockWrite = true,
                hasSafOnly = false
            )
        )
        assertTrue(plan.sanitizedLabel.length <= DiskFilesystemTarget.FAT32.maxLabelLength)
        assertTrue(plan.warnings.any { it.contains("4 GiB") })

        val part1 = DiskPartitionRegion(1, "P1", "GPT", "FAT32", startLba = 10_000L, sectorCount = 100_000L, sizeBytes = 100_000L * 512L)
        val gaps = DiskCapabilityEvaluator.buildUnallocatedRegions(totalCapacityBytes = 200_000L * 512L, sectorSizeBytes = 512, partitions = listOf(part1))
        assertTrue(gaps.isNotEmpty())
        assertTrue(gaps.all { it.isUnallocated })
    }

    // --- 3. Security & Utility Toolkit ---

    @Test
    fun securityToolkit_hashesSignatureHexJsonXmlPasswordAndQr() {
        val hashes = AdvancedSecurityToolkit.computeAllHashes(ByteArrayInputStream("abc".toByteArray()))
        assertEquals("900150983cd24fb0d6963f7d28e17f72", hashes.md5)
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", hashes.sha1)
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", hashes.sha256)
        assertEquals(128, hashes.sha512.length)

        // PDF magic inside fake .jpg should flag mismatch
        val fakeJpg = "%PDF-1.7\n".toByteArray()
        val audit = AdvancedSecurityToolkit.inspectSignature("innocent.jpg", fakeJpg)
        assertTrue(audit.hasExtensionMismatch)
        assertTrue(audit.detectedFormat.contains("PDF"))

        val hex = AdvancedSecurityToolkit.formatHexDump("HELLO".toByteArray())
        assertTrue(hex.contains("48 45 4C 4C 4F") || hex.contains("48 45 4c 4c 4f"))

        val prettyJson = AdvancedSecurityToolkit.prettyFormatJson("""{"a":1,"b":[true,null]}""")
        assertTrue(prettyJson.isSuccess)
        assertTrue(prettyJson.getOrThrow().contains("\n"))

        val prettyXml = AdvancedSecurityToolkit.prettyFormatXml("<root><item id=\"1\">ok</item></root>")
        assertTrue(prettyXml.contains("\n"))

        val pw = AdvancedSecurityToolkit.generatePassword(length = 24)
        assertEquals(24, pw.length)

        val qr = AdvancedSecurityToolkit.generateQrMatrix("BLADERUNNER-OTG")
        assertNotNull(qr)
        assertEquals(qr?.size, qr?.get(0)?.size)
        assertNull(AdvancedSecurityToolkit.generateQrMatrix("X".repeat(120)))
    }

    // --- 4. PDF Studio Planner ---

    @Test
    fun pdfPlanner_reorderRotateRemoveAndHtmlToText() {
        val list = listOf(
            PdfPagePlanItem(sourceUriString = "content://a", sourceFileName = "a.pdf", sourcePageIndex = 0),
            PdfPagePlanItem(sourceUriString = "content://a", sourceFileName = "a.pdf", sourcePageIndex = 1)
        )
        val reordered = PdfStudioPlanner.reorderPage(list, fromIndex = 0, delta = 1)
        assertEquals(1, reordered[0].sourcePageIndex)

        val rotated = PdfStudioPlanner.rotatePage(reordered, index = 0, degreesDelta = 90)
        assertEquals(90, rotated[0].rotationDegrees)

        val removed = PdfStudioPlanner.removePage(rotated, index = 0)
        assertEquals(1, removed.size)

        val plain = PdfStudioPlanner.htmlToPlainText("<h1>Title</h1><p>Hello&nbsp;&amp;&nbsp;World</p>")
        assertTrue(plain.contains("Title"))
        assertTrue(plain.contains("Hello & World"))
    }

    // --- 5. PaperKite Parser ---

    @Test
    fun paperKiteParser_parsesMarkdownHtmlRtfAndSearch() {
        val md = "# Chapter One\nBladeRunner offline reader\n# Chapter Two\nPure Kotlin EPUB engine"
        val doc = PaperKiteParser.parseMarkdown("Book.md", md)
        assertEquals(2, doc.chapters.size)
        val hits = PaperKiteParser.searchInDocument(doc, "EPUB")
        assertEquals(1, hits.size)
        assertEquals(1, hits[0].first)

        val htmlText = PaperKiteParser.stripHtmlToText("<script>x()</script><p>Clean &amp; readable</p>")
        assertEquals("Clean & readable", htmlText)

        val rtfText = PaperKiteParser.stripRtfToText("{\\rtf1\\ansi {\\b Hello} World}")
        assertTrue(rtfText.contains("Hello"))
        assertTrue(rtfText.contains("World"))
    }

    // --- 6. Image Studio Math ---

    @Test
    fun imageRecipeMath_scalesAndBuildsColorMatrix() {
        val (w, h) = ImageRecipeMath.buildTargetDimensions(1000, 500, cropInsetPercent = 0.10f, scalePercent = 50)
        assertEquals(400, w)
        assertEquals(200, h)
        val matrix = ImageRecipeMath.buildCombinedColorMatrixArray(ImageEditRecipe(filterPreset = ImageFilterPreset.SEPIA))
        assertEquals(20, matrix.size)
    }

    // --- 7. Office Suite Formula Engine & OOXML Exporter ---

    @Test
    fun officeSuite_evaluatesFormulasAndExportsValidDocxXlsxCsv() {
        val cells = mapOf(
            "A1" to "10",
            "A2" to "20",
            "A3" to "30",
            "B1" to "=SUM(A1:A3)",
            "B2" to "=AVERAGE(A1:A3)",
            "B3" to "=MIN(A1:A3)",
            "B4" to "=MAX(A1:A3)",
            "B5" to "=COUNT(A1:A3)",
            "B6" to "=IF(B1>50,\"OK\",\"LOW\")",
            "C1" to "=C1"
        )
        assertEquals("60", SpreadsheetFormulaEvaluator.evaluateCellDisplay(cells.getValue("B1"), cells))
        assertEquals("20", SpreadsheetFormulaEvaluator.evaluateCellDisplay(cells.getValue("B2"), cells))
        assertEquals("10", SpreadsheetFormulaEvaluator.evaluateCellDisplay(cells.getValue("B3"), cells))
        assertEquals("30", SpreadsheetFormulaEvaluator.evaluateCellDisplay(cells.getValue("B4"), cells))
        assertEquals("3", SpreadsheetFormulaEvaluator.evaluateCellDisplay(cells.getValue("B5"), cells))
        assertEquals("OK", SpreadsheetFormulaEvaluator.evaluateCellDisplay(cells.getValue("B6"), cells))
        assertTrue(SpreadsheetFormulaEvaluator.evaluateCellDisplay(cells.getValue("C1"), cells).startsWith("#ERR"))

        val draft = OfficeDocDraft(title = "Spec", body = "BladeRunner offline DOCX")
        val docxBytes = OfficeStudioExporter.exportDocxBytes(draft)
        val docxEntries = readZipEntryNames(docxBytes)
        assertTrue("word/document.xml" in docxEntries)
        assertTrue("[Content_Types].xml" in docxEntries)

        val sheet = StudioSpreadsheetDraft(name = "Budget", cols = 3, rows = 3, cells = mapOf("A1" to "Hello, World", "B1" to "42"))
        val csv = OfficeStudioExporter.exportSpreadsheetCsv(sheet)
        assertTrue(csv.contains("\"Hello, World\""))
        val xlsxBytes = OfficeStudioExporter.exportXlsxBytes(sheet)
        val xlsxEntries = readZipEntryNames(xlsxBytes)
        assertTrue("xl/worksheets/sheet1.xml" in xlsxEntries)
    }

    // --- 8. Media Toolkit Bounds ---

    @Test
    fun mediaTrimBounds_validatesMinimumWindow() {
        assertNull(MediaTrimBounds.validate(durationMs = 10_000L, startMs = 5_000L, endMs = 5_200L))
        assertEquals(2_000L to 8_000L, MediaTrimBounds.validate(durationMs = 10_000L, startMs = 2_000L, endMs = 8_000L))
    }

    private fun readZipEntryNames(bytes: ByteArray): Set<String> {
        val names = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                names.add(entry.name)
                entry = zis.nextEntry
            }
        }
        return names
    }
}
