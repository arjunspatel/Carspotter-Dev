package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.RecognitionResult
import com.example.ai.RecognitionStatus
import com.example.model.CarSpot
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OutfitDisplayFont
import com.example.ui.theme.PorcelainSurface
import com.example.ui.theme.RacingRed
import com.example.ui.theme.WarmGold
import com.example.ui.theme.WarmGoldDark
import com.example.util.SocialShareUtil
import java.text.NumberFormat
import java.util.Locale

@Composable
fun TrophyRevealDialog(
    result: RecognitionResult,
    capturedBitmap: Bitmap? = null,
    onRetry: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val car = result.carSpot
    val borderAccent = when {
        result.isSuccess && car != null -> Color(car.rarityTier.colorHex).copy(alpha = 0.42f)
        result.status == RecognitionStatus.NETWORK_OR_TIMEOUT ||
            result.status == RecognitionStatus.AI_SERVICE_ERROR -> WarmGold.copy(alpha = 0.45f)
        else -> RacingRed.copy(alpha = 0.4f)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 448.dp)
                .padding(vertical = 16.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, borderAccent, RoundedCornerShape(8.dp))
                .testTag("trophy_reveal_dialog"),
            color = CardSurface,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!result.isSuccess || car == null) {
                    DiagnosticOrRejectionCard(
                        status = result.status,
                        verdict = result.antiCheatResult.verdict,
                        details = result.antiCheatResult.details,
                        flags = result.antiCheatResult.detectionFlags,
                        capturedBitmap = capturedBitmap,
                        onRetry = onRetry,
                        onDismiss = onDismiss
                    )
                } else {
                    TrophySuccessContent(
                        car = car,
                        coinsAwarded = result.coinsAwarded,
                        saveWarningMessage = result.saveWarningMessage,
                        capturedBitmap = capturedBitmap,
                        context = context,
                        onDismiss = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun TrophySuccessContent(
    car: CarSpot,
    coinsAwarded: Int,
    saveWarningMessage: String? = null,
    capturedBitmap: Bitmap? = null,
    context: Context,
    onDismiss: () -> Unit
) {
    val tierColor = Color(car.rarityTier.colorHex)

    // Top Rarity Header (borderless inline metrics)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trophy_rarity_header"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = tierColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "RARITY • TROPHY UNLOCKED",
                        color = InkMuted,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = car.rarityTier.label.uppercase(),
                        fontFamily = OutfitDisplayFont,
                        color = tierColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = (-0.2).sp
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${car.rarityScore}/100 • +${car.pointsAwarded} PTS",
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                if (coinsAwarded > 0) {
                    Text(
                        text = "+$coinsAwarded COINS",
                        color = CobaltAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier.testTag("trophy_coins_awarded_pill")
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
    }

    // Captured / Identified Car Photo
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(PorcelainSurface)
    ) {
        if (capturedBitmap != null) {
            Image(
                bitmap = capturedBitmap.asImageBitmap(),
                contentDescription = "${car.make} ${car.model}",
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            CarSpotImage(
                car = car,
                modifier = Modifier.matchParentSize()
            )
        }
    }

    // Car Title & Verification Status
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "${car.year} ${car.make} ${car.model}",
            fontFamily = OutfitDisplayFont,
            color = InkPrimary,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
            style = TextStyle(fontFeatureSettings = "tnum"),
            textAlign = TextAlign.Center
        )
        Text(
            text = car.trim,
            color = InkMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(top = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = null,
                tint = CobaltAccent,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "AI Verified • ${car.antiCheatDetails}",
                color = InkSecondary,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }
    }

    if (!saveWarningMessage.isNullOrBlank()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("trophy_save_warning_banner"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Error,
                contentDescription = null,
                tint = WarmGoldDark,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = saveWarningMessage,
                color = WarmGoldDark,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 15.sp
            )
        }
    }

    // Performance Specs Grid (open, borderless cells)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SpecBadge(
                icon = Icons.Default.ElectricBolt,
                title = "HORSEPOWER",
                value = "${car.horsepower} HP",
                accentColor = InkPrimary,
                modifier = Modifier.weight(1f)
            )
            SpecBadge(
                icon = Icons.Default.Speed,
                title = "0-60 MPH",
                value = "${car.zeroToSixtyMph}s",
                accentColor = CobaltAccent,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SpecBadge(
                icon = Icons.Default.Speed,
                title = "TOP SPEED",
                value = "${car.topSpeedMph} MPH",
                accentColor = InkPrimary,
                modifier = Modifier.weight(1f)
            )
            val formattedPrice = NumberFormat.getCurrencyInstance(Locale.US).apply {
                maximumFractionDigits = 0
            }.format(car.estimatedPriceUsd)
            SpecBadge(
                icon = Icons.Default.AttachMoney,
                title = "EST. PRICE",
                value = formattedPrice,
                accentColor = CobaltAccent,
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = "Horsepower, 0–60, top speed, and MSRP are AI-estimated.",
            color = InkMuted,
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }

    HorizontalDivider(thickness = 1.dp, color = HairlineBorder)

    // Powertrain, Description & Location
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "POWERTRAIN & AERO",
            color = InkMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
        Text(
            text = "${car.engineType} • ${car.drivetrain}",
            color = InkPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = car.description,
            color = InkSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
        Text(
            text = "Trivia: ${car.trivia}",
            color = CobaltAccent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 15.sp
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = CobaltAccent,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = car.locationName,
                color = InkMuted,
                fontSize = 11.sp
            )
        }
    }

    HorizontalDivider(thickness = 1.dp, color = HairlineBorder)

    // Secondary Share Row (minimal ghost buttons)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SocialPlatformButton(
            platformName = "X",
            containerColor = Color.Transparent,
            contentColor = InkPrimary,
            onClick = { SocialShareUtil.shareToTwitter(context, car) },
            modifier = Modifier.weight(1f),
            testTag = "share_twitter_button"
        )
        SocialPlatformButton(
            platformName = "Instagram",
            containerColor = Color.Transparent,
            contentColor = InkSecondary,
            onClick = { SocialShareUtil.shareToInstagram(context, car) },
            modifier = Modifier.weight(1f),
            testTag = "share_instagram_button"
        )
        SocialPlatformButton(
            platformName = "Facebook",
            containerColor = Color.Transparent,
            contentColor = CobaltAccent,
            onClick = { SocialShareUtil.shareToFacebook(context, car) },
            modifier = Modifier.weight(1f),
            testTag = "share_facebook_button"
        )
        IconButton(
            onClick = { SocialShareUtil.shareGeneric(context, car) },
            modifier = Modifier
                .size(48.dp)
                .testTag("share_generic_button")
        ) {
            Icon(
                imageVector = Icons.Default.Public,
                contentDescription = "Share to other apps",
                tint = InkPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }

    // Single Primary 3D Tactile Action Button
    TactilePrimaryButton(
        onClick = onDismiss,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("collect_trophy_button")
    ) {
        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(17.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Add to Trophy Garage", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
fun SocialPlatformButton(
    platformName: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    TextButton(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Text(
            text = platformName,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun DiagnosticOrRejectionCard(
    status: RecognitionStatus,
    verdict: String,
    details: String,
    flags: List<String>,
    capturedBitmap: Bitmap? = null,
    onRetry: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isConnectivityOrServiceIssue =
        status == RecognitionStatus.NETWORK_OR_TIMEOUT || status == RecognitionStatus.AI_SERVICE_ERROR
    val accentColor = if (isConnectivityOrServiceIssue) WarmGold else RacingRed

    val headerLabel = when (status) {
        RecognitionStatus.REJECTED_CHEAT -> "ANTI-CHEAT REJECTION"
        RecognitionStatus.NO_VEHICLE -> "NO VEHICLE DETECTED"
        RecognitionStatus.NETWORK_OR_TIMEOUT -> "CONNECTION / TIMEOUT"
        RecognitionStatus.AI_SERVICE_ERROR -> "AI SERVICE DIAGNOSTIC"
        RecognitionStatus.SUCCESS -> ""
    }

    val headerIcon = when (status) {
        RecognitionStatus.NETWORK_OR_TIMEOUT -> Icons.Default.WifiOff
        RecognitionStatus.NO_VEHICLE -> Icons.Default.DirectionsCar
        else -> Icons.Default.Error
    }

    val dismissLabel = when (status) {
        RecognitionStatus.REJECTED_CHEAT -> "Try Authentic Sighting"
        RecognitionStatus.NO_VEHICLE -> "Point Camera at a Car"
        else -> "Retake Photo"
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = headerIcon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(30.dp)
        )
        Text(
            text = headerLabel,
            color = accentColor,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.9.sp
        )
        Text(
            text = verdict,
            fontFamily = OutfitDisplayFont,
            color = InkPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            textAlign = TextAlign.Center
        )
        Text(
            text = details,
            color = InkSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            lineHeight = 17.sp
        )
    }

    if (capturedBitmap != null) {
        Box(
            modifier = Modifier
                .size(124.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            Image(
                bitmap = capturedBitmap.asImageBitmap(),
                contentDescription = "Captured Photo",
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
        }
    }

    if (flags.isNotEmpty()) {
        HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (isConnectivityOrServiceIssue) "DIAGNOSTIC DETAILS" else "DETECTED SIGNALS",
                color = InkMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            flags.forEach { flag ->
                Text(
                    text = "• $flag",
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isConnectivityOrServiceIssue && onRetry != null) {
            TactilePrimaryButton(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("retry_analysis_button")
            ) {
                Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Retry Identification", fontWeight = FontWeight.SemiBold)
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("dismiss_cheat_button")
            ) {
                Text(
                    text = dismissLabel,
                    color = InkSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            TactilePrimaryButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dismiss_cheat_button")
            ) {
                Text(dismissLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun SpecBadge(
    icon: ImageVector,
    title: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(PorcelainSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                color = InkMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = OutfitDisplayFont,
            color = InkPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}
