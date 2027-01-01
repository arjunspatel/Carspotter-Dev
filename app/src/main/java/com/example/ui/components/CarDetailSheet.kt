package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.util.SocialShareUtil
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarDetailSheet(
    car: CarSpot,
    onDismiss: () -> Unit,
    onDelete: (CarSpot) -> Unit,
    canDelete: Boolean = true,
    spottedByLabel: String? = null
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tierColor = Color(car.rarityTier.colorHex)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardSurface,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
        modifier = Modifier.testTag("car_detail_sheet")
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 448.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${car.rarityTier.label.uppercase()} • ${car.rarityScore}/100",
                        color = tierColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "+${car.pointsAwarded} PTS",
                        color = InkMuted,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_detail_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = InkSecondary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(PorcelainSurface)
            ) {
                CarSpotImage(
                    car = car,
                    modifier = Modifier.matchParentSize()
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${car.year} ${car.make} ${car.model}",
                    fontFamily = OutfitDisplayFont,
                    color = InkPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = car.trim,
                    color = InkMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )

                val dateFormatted = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
                    .format(Date(car.timestamp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = CobaltAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${car.locationName} • $dateFormatted",
                        color = InkSecondary,
                        fontSize = 12.sp
                    )
                }

                if (!spottedByLabel.isNullOrBlank()) {
                    Text(
                        text = spottedByLabel,
                        color = CobaltAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = CobaltAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Authenticity Certified (Confidence: ${(car.antiCheatConfidence * 100).toInt()}%)",
                        color = CobaltAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Specs Grid
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SpecBadge(
                        icon = Icons.Default.ElectricBolt,
                        title = "HORSEPOWER",
                        value = "${car.horsepower} HP",
                        accentColor = WarmGold,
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
                        accentColor = RacingRed,
                        modifier = Modifier.weight(1f)
                    )
                    val formattedPrice = NumberFormat.getCurrencyInstance(Locale.US).apply {
                        maximumFractionDigits = 0
                    }.format(car.estimatedPriceUsd)
                    SpecBadge(
                        icon = Icons.Default.AttachMoney,
                        title = "EST. MSRP",
                        value = formattedPrice,
                        accentColor = InkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = HairlineBorder)

            // Engine & Trivia (open typography without nested card)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "ENGINE SPECIFICATION",
                    color = InkMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "${car.engineType} • ${car.drivetrain}",
                    color = InkPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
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
                    lineHeight = 16.sp
                )
            }

            HorizontalDivider(thickness = 1.dp, color = HairlineBorder)

            // Actions: Single Tactile Primary Button + Ghost Secondaries
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TactilePrimaryButton(
                    onClick = { SocialShareUtil.shareGeneric(context, car) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_share_generic")
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Spot Card", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }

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
                        testTag = "detail_share_twitter"
                    )
                    SocialPlatformButton(
                        platformName = "Instagram",
                        containerColor = Color.Transparent,
                        contentColor = InkSecondary,
                        onClick = { SocialShareUtil.shareToInstagram(context, car) },
                        modifier = Modifier.weight(1f),
                        testTag = "detail_share_instagram"
                    )
                    SocialPlatformButton(
                        platformName = "Facebook",
                        containerColor = Color.Transparent,
                        contentColor = CobaltAccent,
                        onClick = { SocialShareUtil.shareToFacebook(context, car) },
                        modifier = Modifier.weight(1f),
                        testTag = "detail_share_facebook"
                    )
                    IconButton(
                        onClick = { SocialShareUtil.shareGeneric(context, car) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = "Share",
                            tint = InkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (canDelete) {
                    TextButton(
                        onClick = { onDelete(car) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("detail_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = RacingRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Remove from Garage",
                            color = RacingRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
