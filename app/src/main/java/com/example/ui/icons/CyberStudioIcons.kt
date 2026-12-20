package com.example.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Additional lightweight 24dp vector icons for the 13 BladeRunner OTG Studio modules,
 * keeping release APK compact without material-icons-extended.
 */
object CyberStudioIcons {

    val DiskStudio: ImageVector by lazy {
        icon("DiskStudio") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
                curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
                close()
                moveTo(12f, 15.5f)
                curveTo(10.07f, 15.5f, 8.5f, 13.93f, 8.5f, 12f)
                curveTo(8.5f, 10.07f, 10.07f, 8.5f, 12f, 8.5f)
                curveTo(13.93f, 8.5f, 15.5f, 10.07f, 15.5f, 12f)
                curveTo(15.5f, 13.93f, 13.93f, 15.5f, 12f, 15.5f)
                close()
                moveTo(12f, 11f)
                curveTo(11.45f, 11f, 11f, 11.45f, 11f, 12f)
                curveTo(11f, 12.55f, 11.45f, 13f, 12f, 13f)
                curveTo(12.55f, 13f, 13f, 12.55f, 13f, 12f)
                curveTo(13f, 11.45f, 12.55f, 11f, 12f, 11f)
                close()
            }
        }
    }

    val PdfStudio: ImageVector by lazy {
        icon("PdfStudio") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(14f, 2f); horizontalLineTo(6f); curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
                verticalLineTo(20f); curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f); horizontalLineTo(18f)
                curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f); verticalLineTo(8f); lineTo(14f, 2f); close()
                moveTo(13f, 9f); verticalLineTo(3.5f); lineTo(18.5f, 9f); horizontalLineTo(13f); close()
                moveTo(9f, 14f); horizontalLineTo(15f); verticalLineTo(16f); horizontalLineTo(9f); close()
                moveTo(9f, 17f); horizontalLineTo(13f); verticalLineTo(19f); horizontalLineTo(9f); close()
            }
        }
    }

    val ImageStudio: ImageVector by lazy {
        icon("ImageStudio") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 5f); verticalLineTo(19f); curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
                horizontalLineTo(19f); curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f); verticalLineTo(5f)
                curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f); horizontalLineTo(5f); curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f); close()
                moveTo(19f, 19f); horizontalLineTo(5f); verticalLineTo(5f); horizontalLineTo(19f); close()
                moveTo(14f, 13f); lineTo(11f, 17f); lineTo(9f, 14.5f); lineTo(6.5f, 18f); horizontalLineTo(17.5f); close()
                moveTo(9f, 10.5f); curveTo(9.83f, 10.5f, 10.5f, 9.83f, 10.5f, 9f); curveTo(10.5f, 8.17f, 9.83f, 7.5f, 9f, 7.5f)
                curveTo(8.17f, 7.5f, 7.5f, 8.17f, 7.5f, 9f); curveTo(7.5f, 9.83f, 8.17f, 10.5f, 9f, 10.5f); close()
            }
        }
    }

    val OfficeSuite: ImageVector by lazy {
        icon("OfficeSuite") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 3f); horizontalLineTo(20f); curveTo(21.1f, 3f, 22f, 3.9f, 22f, 5f)
                verticalLineTo(19f); curveTo(22f, 20.1f, 21.1f, 21f, 20f, 21f); horizontalLineTo(4f)
                curveTo(2.9f, 21f, 2f, 20.1f, 2f, 19f); verticalLineTo(5f); curveTo(2f, 3.9f, 2.9f, 3f, 4f, 3f); close()
                moveTo(4f, 9f); horizontalLineTo(10f); verticalLineTo(19f); horizontalLineTo(4f); close()
                moveTo(12f, 9f); horizontalLineTo(20f); verticalLineTo(13f); horizontalLineTo(12f); close()
                moveTo(12f, 15f); horizontalLineTo(20f); verticalLineTo(19f); horizontalLineTo(12f); close()
            }
        }
    }

    val PaperKite: ImageVector by lazy {
        icon("PaperKite") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(21f, 5f); curveTo(19.89f, 4.65f, 18.67f, 4.5f, 17.5f, 4.5f)
                curveTo(15.55f, 4.5f, 13.45f, 4.9f, 12f, 6f)
                curveTo(10.55f, 4.9f, 8.45f, 4.5f, 6.5f, 4.5f)
                curveTo(4.55f, 4.5f, 2.45f, 4.9f, 1f, 6f)
                verticalLineTo(20.65f); curveTo(1f, 20.9f, 1.25f, 21.15f, 1.5f, 21.15f)
                curveTo(1.6f, 21.15f, 1.65f, 21.1f, 1.75f, 21.1f)
                curveTo(3.1f, 20.45f, 5.05f, 20f, 6.5f, 20f)
                curveTo(8.45f, 20f, 10.55f, 20.4f, 12f, 21.5f)
                curveTo(13.35f, 20.65f, 15.8f, 20f, 17.5f, 20f)
                curveTo(19.15f, 20f, 20.85f, 20.3f, 22.25f, 21.05f)
                curveTo(22.35f, 21.1f, 22.4f, 21.1f, 22.5f, 21.1f)
                curveTo(22.75f, 21.1f, 23f, 20.85f, 23f, 20.6f)
                verticalLineTo(6f); curveTo(22.4f, 5.55f, 21.75f, 5.25f, 21f, 5f); close()
                moveTo(21f, 18.5f); curveTo(19.9f, 18.15f, 18.7f, 18f, 17.5f, 18f)
                curveTo(15.8f, 18f, 13.35f, 18.65f, 12f, 19.5f); verticalLineTo(8f)
                curveTo(13.35f, 7.15f, 15.8f, 6.5f, 17.5f, 6.5f)
                curveTo(18.7f, 6.5f, 19.9f, 6.65f, 21f, 7f); close()
            }
        }
    }

    val Scanner: ImageVector by lazy {
        icon("Scanner") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 3f); horizontalLineTo(9f); verticalLineTo(5f); horizontalLineTo(5f); verticalLineTo(9f); horizontalLineTo(3f); close()
                moveTo(15f, 3f); horizontalLineTo(21f); verticalLineTo(9f); horizontalLineTo(19f); verticalLineTo(5f); horizontalLineTo(15f); close()
                moveTo(3f, 15f); horizontalLineTo(5f); verticalLineTo(19f); horizontalLineTo(9f); verticalLineTo(21f); horizontalLineTo(3f); close()
                moveTo(19f, 15f); horizontalLineTo(21f); verticalLineTo(21f); horizontalLineTo(15f); verticalLineTo(19f); horizontalLineTo(19f); close()
                moveTo(6f, 11f); horizontalLineTo(18f); verticalLineTo(13f); horizontalLineTo(6f); close()
            }
        }
    }

    val StudioHub: ImageVector by lazy {
        icon("StudioHub") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 4f); horizontalLineTo(10f); verticalLineTo(10f); horizontalLineTo(4f); close()
                moveTo(14f, 4f); horizontalLineTo(20f); verticalLineTo(10f); horizontalLineTo(14f); close()
                moveTo(4f, 14f); horizontalLineTo(10f); verticalLineTo(20f); horizontalLineTo(4f); close()
                moveTo(14f, 14f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(14f); close()
            }
        }
    }

    val QrCode: ImageVector by lazy {
        icon("QrCode") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 3f); horizontalLineTo(11f); verticalLineTo(11f); horizontalLineTo(3f); close()
                moveTo(5f, 5f); verticalLineTo(9f); horizontalLineTo(9f); verticalLineTo(5f); close()
                moveTo(13f, 3f); horizontalLineTo(21f); verticalLineTo(11f); horizontalLineTo(13f); close()
                moveTo(15f, 5f); verticalLineTo(9f); horizontalLineTo(19f); verticalLineTo(5f); close()
                moveTo(3f, 13f); horizontalLineTo(11f); verticalLineTo(21f); horizontalLineTo(3f); close()
                moveTo(5f, 15f); verticalLineTo(19f); horizontalLineTo(9f); verticalLineTo(15f); close()
                moveTo(13f, 13f); horizontalLineTo(16f); verticalLineTo(16f); horizontalLineTo(13f); close()
                moveTo(18f, 13f); horizontalLineTo(21f); verticalLineTo(16f); horizontalLineTo(18f); close()
                moveTo(16f, 16f); horizontalLineTo(18f); verticalLineTo(18f); horizontalLineTo(16f); close()
                moveTo(13f, 18f); horizontalLineTo(16f); verticalLineTo(21f); horizontalLineTo(13f); close()
                moveTo(18f, 18f); horizontalLineTo(21f); verticalLineTo(21f); horizontalLineTo(18f); close()
            }
        }
    }

    val SettingsGear: ImageVector by lazy {
        icon("SettingsGear") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.14f, 12.94f)
                curveTo(19.18f, 12.64f, 19.2f, 12.33f, 19.2f, 12f)
                curveTo(19.2f, 11.67f, 19.18f, 11.36f, 19.13f, 11.06f)
                lineTo(21.16f, 9.48f); lineTo(19.24f, 6.16f); lineTo(16.85f, 7.12f)
                curveTo(16.36f, 6.74f, 15.82f, 6.43f, 15.24f, 6.19f)
                lineTo(14.88f, 3.65f); horizontalLineTo(11.04f); lineTo(10.68f, 6.19f)
                curveTo(10.1f, 6.43f, 9.56f, 6.75f, 9.07f, 7.12f)
                lineTo(6.68f, 6.16f); lineTo(4.76f, 9.48f); lineTo(6.79f, 11.06f)
                curveTo(6.74f, 11.36f, 6.72f, 11.68f, 6.72f, 12f)
                curveTo(6.72f, 12.32f, 6.74f, 12.64f, 6.79f, 12.94f)
                lineTo(4.76f, 14.52f); lineTo(6.68f, 17.84f); lineTo(9.07f, 16.88f)
                curveTo(9.56f, 17.26f, 10.1f, 17.57f, 10.68f, 17.81f)
                lineTo(11.04f, 20.35f); horizontalLineTo(14.88f); lineTo(15.24f, 17.81f)
                curveTo(15.82f, 17.57f, 16.36f, 17.25f, 16.85f, 16.88f)
                lineTo(19.24f, 17.84f); lineTo(21.16f, 14.52f); close()
                moveTo(12.96f, 15.5f)
                curveTo(11.03f, 15.5f, 9.46f, 13.93f, 9.46f, 12f)
                curveTo(9.46f, 10.07f, 11.03f, 8.5f, 12.96f, 8.5f)
                curveTo(14.89f, 8.5f, 16.46f, 10.07f, 16.46f, 12f)
                curveTo(16.46f, 13.93f, 14.89f, 15.5f, 12.96f, 15.5f); close()
            }
        }
    }

    val TerminalCode: ImageVector by lazy {
        icon("TerminalCode") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20f, 4f); horizontalLineTo(4f); curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f)
                verticalLineTo(18f); curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f); horizontalLineTo(20f)
                curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f); verticalLineTo(6f); curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f); close()
                moveTo(20f, 18f); horizontalLineTo(4f); verticalLineTo(8f); horizontalLineTo(20f); close()
                moveTo(7f, 10f); lineTo(10f, 13f); lineTo(7f, 16f); lineTo(5.6f, 14.6f); lineTo(7.2f, 13f); lineTo(5.6f, 11.4f); close()
                moveTo(12f, 14f); horizontalLineTo(18f); verticalLineTo(16f); horizontalLineTo(12f); close()
            }
        }
    }

    private inline fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }
}
