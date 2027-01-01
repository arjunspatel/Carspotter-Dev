package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.font.FontStyle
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
import com.example.ui.theme.CobaltSoft
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OutfitDisplayFont
import com.example.ui.theme.PorcelainSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RacingRed
import com.example.ui.theme.RacingRedSoft
import com.example.ui.theme.WarmGold
import com.example.ui.theme.WarmGoldDark
import com.example.ui.theme.WarmGoldSoft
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
                    .padding(16.dp),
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

    // Top Rarity Header Banner
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(PorcelainSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("trophy_rarity_header"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(CardSurface)
                    .border(1.dp, tierColor, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = tierColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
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
                    fontSize = 14.sp,
                    letterSpacing = (-0.2).sp
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(CardSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${car.rarityScore}/100",
                        color = tierColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(InkPrimary)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "+${car.pointsAwarded} PTS",
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            if (coinsAwarded > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(CobaltSoft)
                        .border(1.dp, CobaltAccent.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("trophy_coins_awarded_pill")
                ) {
                    Text(
                        text = "+$coinsAwarded COINS",
                        color = CobaltAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Captured / Identified Car Photo
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(PorcelainSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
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

    Spacer(modifier = Modifier.height(12.dp))

    // Car Title & Trim
    Text(
        text = "${car.year} ${car.make} ${car.model}",
        fontFamily = OutfitDisplayFont,
        color = InkPrimary,
        fontSize = 20.sp,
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

    Spacer(modifier = Modifier.height(12.dp))

    // Anti-Cheat Verification Badge
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CobaltSoft)
            .border(1.dp, CobaltAccent.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.VerifiedUser,
            contentDescription = null,
            tint = CobaltAccent,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = "AI VEHICLE CHECK • SPECS ESTIMATED",
                color = CobaltAccent,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.5.sp
            )
            Text(
                text = car.antiCheatDetails,
                color = InkSecondary,
                fontSize = 10.sp,
                lineHeight = 14.sp
            )
        }
    }

    if (!saveWarningMessage.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(WarmGoldSoft)
                .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp)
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
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 14.sp
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Performance Specs Grid
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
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

    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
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

    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "Horsepower, 0–60, top speed, and MSRP are AI-estimated.",
        color = InkMuted,
        fontSize = 10.sp,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(10.dp))

    // Powertrain & Description Card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(PorcelainSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Text(
            text = "POWERTRAIN & AERO",
            color = InkMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = car.engineType,
            color = InkPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = car.drivetrain,
            color = InkSecondary,
            fontSize = 11.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = car.description,
            color = InkSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Trivia: ${car.trivia}",
            color = CobaltAccent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 15.sp
        )
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Location stamp
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = null,
            tint = CobaltAccent,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = car.locationName,
            color = InkSecondary,
            fontSize = 11.sp
        )
    }

    Spacer(modifier = Modifier.height(14.dp))

    // SOCIAL MEDIA SHARING SECTION
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(PorcelainSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SHARE VEHICLE FINDING",
                color = InkMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = null,
                tint = CobaltAccent,
                modifier = Modifier.size(14.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(CardSurface)
                .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
                .padding(10.dp)
        ) {
            Text(
                text = "\"I just spotted a ${car.make} ${car.model} with Auto Spotter! #AutoSpotter #CarSpotting\"",
                color = InkSecondary,
                fontSize = 11.sp,
                fontStyle = FontStyle.Italic
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SocialPlatformButton(
                platformName = "X / Twitter",
                containerColor = InkPrimary,
                contentColor = PureWhite,
                onClick = { SocialShareUtil.shareToTwitter(context, car) },
                modifier = Modifier.weight(1f),
                testTag = "share_twitter_button"
            )
            SocialPlatformButton(
                platformName = "Instagram",
                containerColor = InkSecondary,
                contentColor = PureWhite,
                onClick = { SocialShareUtil.shareToInstagram(context, car) },
                modifier = Modifier.weight(1f),
                testTag = "share_instagram_button"
            )
            SocialPlatformButton(
                platformName = "Facebook",
                containerColor = CobaltAccent,
                contentColor = PureWhite,
                onClick = { SocialShareUtil.shareToFacebook(context, car) },
                modifier = Modifier.weight(1f),
                testTag = "share_facebook_button"
            )

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(CardSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
                    .clickable { SocialShareUtil.shareGeneric(context, car) }
                    .testTag("share_generic_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = "Share to other apps",
                    tint = InkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Bottom Action: Add to Garage
    Button(
        onClick = onDismiss,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("collect_trophy_button"),
        colors = ButtonDefaults.buttonColors(
            containerColor = CobaltAccent,
            contentColor = PureWhite
        ),
        shape = RoundedCornerShape(6.dp)
    ) {
        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(17.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Add to Trophy Garage", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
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
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(containerColor)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = platformName,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp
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
    val softColor = if (isConnectivityOrServiceIssue) WarmGoldSoft else RacingRedSoft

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

    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(softColor)
            .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = headerIcon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(28.dp)
        )
    }
    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = headerLabel,
        color = accentColor,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 0.9.sp
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = verdict,
        fontFamily = OutfitDisplayFont,
        color = InkPrimary,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
        textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = details,
        color = InkSecondary,
        fontSize = 12.sp,
        textAlign = TextAlign.Center,
        lineHeight = 17.sp
    )

    if (capturedBitmap != null) {
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .size(124.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
        ) {
            Image(
                bitmap = capturedBitmap.asImageBitmap(),
                contentDescription = "Captured Photo",
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(PorcelainSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Text(
            text = if (isConnectivityOrServiceIssue) "DIAGNOSTIC DETAILS:" else "DETECTED SIGNALS:",
            color = InkMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
        flags.forEach { flag ->
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "• $flag",
                color = accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    if (isConnectivityOrServiceIssue && onRetry != null) {
        Button(
            onClick = onRetry,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("retry_analysis_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = CobaltAccent,
                contentColor = PureWhite
            ),
            shape = RoundedCornerShape(6.dp)
        ) {
            Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Retry Identification", fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("dismiss_cheat_button"),
        border = BorderStroke(1.dp, HairlineBorder),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = when (status) {
                RecognitionStatus.REJECTED_CHEAT -> "Try Authentic Sighting"
                RecognitionStatus.NO_VEHICLE -> "Point Camera at a Car"
                else -> "Retake Photo"
            },
            color = InkPrimary,
            fontWeight = FontWeight.SemiBold
        )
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
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(PorcelainSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Column {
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
}
