package com.matrixbladerunner.apex.feature.welcome

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.TelemetryMonoSmall
import com.matrixbladerunner.apex.core.common.ApexIdentity
import com.matrixbladerunner.apex.core.designsystem.ApexBrandLogo
import com.matrixbladerunner.apex.core.designsystem.ApexBrandPalette

/**
 * First-launch / replayable offline welcome screen for Matrix BladeRunner Apex.
 * Zero login, zero network, zero ads — launches straight into the user's local workspace.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApexWelcomeScreen(
    onEnterWorkspace: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onEnterWorkspace)

    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }
    val alpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 480),
        label = "apex_welcome_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ApexBrandPalette.ObsidianDeep,
                        ApexBrandPalette.SteelSurface,
                        ApexBrandPalette.ObsidianDeep
                    )
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .alpha(alpha)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ApexBrandPalette.ElectricCyan.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ApexBrandPalette.ElectricCyan.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "${ApexIdentity.RELEASE_IDENTITY}  •  v${ApexIdentity.VERSION_NAME}",
                    style = TelemetryMonoSmall,
                    color = ApexBrandPalette.ElectricCyan,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            ApexBrandLogo(size = 112.dp)

            Text(
                text = ApexIdentity.SHORT_APP_NAME,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = ApexBrandPalette.SignalWhite,
                textAlign = TextAlign.Center
            )

            Text(
                text = ApexIdentity.OFFICIAL_APP_NAME,
                style = MaterialTheme.typography.bodyMedium,
                color = ApexBrandPalette.SignalWhite.copy(alpha = 0.72f),
                textAlign = TextAlign.Center
            )

            Text(
                text = ApexIdentity.TAGLINE,
                style = TelemetryMonoSmall.copy(letterSpacing = 1.2.sp, lineHeight = 18.sp),
                color = ApexBrandPalette.TitaniumGold,
                textAlign = TextAlign.Center
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.05f),
                border = BorderStroke(1.dp, ApexBrandPalette.ElectricCyan.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Offline privacy badge",
                            tint = ApexBrandPalette.EmeraldPulse
                        )
                        Text(
                            text = "Private • Offline-First • Independent App",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = ApexBrandPalette.SignalWhite
                        )
                    }
                    ApexIdentity.privacyGuarantees.forEach { line ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ApexBrandPalette.EmeraldPulse
                            )
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexBrandPalette.SignalWhite.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val badges = listOf(
                    "File Manager",
                    "USB OTG",
                    "Disk Studio",
                    "PDF Studio",
                    "PaperKite",
                    "Office Suite",
                    "Image Lab",
                    "Scanner",
                    "Media Toolkit",
                    "Security Lab"
                )
                badges.forEach { label ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ApexBrandPalette.SteelSurface,
                        border = BorderStroke(1.dp, ApexBrandPalette.EmeraldPulse.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexBrandPalette.SignalWhite.copy(alpha = 0.88f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onEnterWorkspace,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("apex_enter_workspace_btn"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ApexBrandPalette.ElectricCyan,
                    contentColor = ApexBrandPalette.ObsidianDeep
                )
            ) {
                Text(
                    text = "Enter Apex Workspace",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.widthIn(min = 8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Continue to dashboard"
                )
            }

            Text(
                text = "Published by ${ApexIdentity.DEVELOPER_NAME}  •  ${ApexIdentity.LICENSE_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = ApexBrandPalette.SignalWhite.copy(alpha = 0.56f),
                textAlign = TextAlign.Center
            )
        }
    }
}
