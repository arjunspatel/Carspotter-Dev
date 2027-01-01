package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.FriendRelationStatus
import com.example.model.LeaderboardCategory
import com.example.model.LeaderboardEntry
import com.example.model.LeaderboardTimeframe
import com.example.model.PlayerSearchResult
import com.example.model.RadarSighting
import com.example.model.SpotterProfile
import com.example.model.UserProfile
import com.example.model.UserWallet
import com.example.ui.CarSpotterViewModel
import com.example.ui.CommunitySection
import com.example.ui.components.SkeletonRowCard
import com.example.util.AppLinks
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CobaltSoft
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MistSurface
import com.example.ui.theme.OutfitDisplayFont
import com.example.ui.theme.PorcelainSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RacingRed
import com.example.ui.theme.SlateAccent
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityScreen(
    viewModel: CarSpotterViewModel,
    authUser: FirebaseUser,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit = {}
) {
    val leaderboard by viewModel.leaderboard.collectAsStateWithLifecycle()
    val leaderboardCategory by viewModel.leaderboardCategory.collectAsStateWithLifecycle()
    val leaderboardTimeframe by viewModel.leaderboardTimeframe.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val userWallet by viewModel.userWallet.collectAsStateWithLifecycle()
    val searchQuery by viewModel.playerSearchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val communitySection by viewModel.communitySection.collectAsStateWithLifecycle()
    val isCommunityLoading by viewModel.isCommunityLoading.collectAsStateWithLifecycle()
    val publicSpotters by viewModel.publicSpotters.collectAsStateWithLifecycle()
    val friendIds by viewModel.friendIds.collectAsStateWithLifecycle()
    val incomingRequests by viewModel.incomingFriendRequests.collectAsStateWithLifecycle()
    val outgoingRequests by viewModel.outgoingFriendRequests.collectAsStateWithLifecycle()
    val radarSightings by viewModel.radarSightings.collectAsStateWithLifecycle()
    val approximateLocation by viewModel.approximatePublicLocation.collectAsStateWithLifecycle()
    val isDeletingAccount by viewModel.isDeletingAccount.collectAsStateWithLifecycle()

    var selectedSpotterId by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshCommunity()
    }

    val otherRealSpottersCount = remember(publicSpotters, viewModel.currentUserId) {
        publicSpotters.count { it.userId != viewModel.currentUserId }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .testTag("community_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LIVE SPOTTERS",
                        color = CobaltAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.0.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Community.",
                        fontFamily = OutfitDisplayFont,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                        letterSpacing = (-0.6).sp
                    )
                    Text(
                        text = "Standings, rankings, and spotter search",
                        fontSize = 12.sp,
                        color = InkMuted
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { viewModel.refreshCommunity() },
                        enabled = !isCommunityLoading,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(PorcelainSurface)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                            .testTag("community_refresh_button")
                    ) {
                        if (isCommunityLoading) {
                            CircularProgressIndicator(
                                color = CobaltAccent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh Community",
                                tint = InkPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    val searchActive = communitySection == CommunitySection.SEARCH
                    IconButton(
                        onClick = {
                            viewModel.setCommunitySection(
                                if (searchActive) CommunitySection.STANDINGS else CommunitySection.SEARCH
                            )
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (searchActive) CobaltAccent else PorcelainSurface)
                            .border(1.dp, if (searchActive) CobaltAccent else HairlineBorder, RoundedCornerShape(8.dp))
                            .testTag("search_players_toggle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search Accounts",
                            tint = if (searchActive) PureWhite else InkPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // Segmented Leaderboard / Search Accounts Switcher
        item {
            CommunitySectionTabs(
                selectedSection = communitySection,
                standingsCount = leaderboard.size,
                otherAccountsCount = otherRealSpottersCount,
                onSelectSection = { viewModel.setCommunitySection(it) }
            )
        }

        if (communitySection == CommunitySection.SEARCH) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    border = BorderStroke(1.dp, HairlineBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = CobaltAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "FIND SPOTTERS",
                                color = CobaltAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setPlayerSearchQuery(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("player_search_input"),
                            placeholder = {
                                Text(
                                    text = "Search by name, @handle, rank, or car...",
                                    color = InkMuted,
                                    fontSize = 13.sp
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(6.dp),
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { viewModel.setPlayerSearchQuery("") }) {
                                        Icon(
                                            Icons.Default.Clear,
                                            contentDescription = "Clear Search",
                                            tint = InkMuted
                                        )
                                    }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = PorcelainSurface,
                                unfocusedContainerColor = PorcelainSurface,
                                focusedBorderColor = CobaltAccent,
                                unfocusedBorderColor = HairlineBorder,
                                focusedTextColor = InkPrimary,
                                unfocusedTextColor = InkPrimary
                            )
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Your searchable handle: ${userProfile.handle}",
                            color = InkMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            item {
                Text(
                    text = if (searchQuery.isBlank()) {
                        "DISCOVER SPOTTERS (${searchResults.size})"
                    } else {
                        "MATCHING SPOTTERS (${searchResults.size})"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkMuted,
                    letterSpacing = 1.0.sp,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            if (isCommunityLoading && searchResults.isEmpty()) {
                item {
                    LoadingCommunityCard()
                }
            } else if (searchResults.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = CardSurface),
                        border = BorderStroke(1.dp, HairlineBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PorcelainSurface)
                                    .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = InkMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (searchQuery.isBlank()) {
                                    "No other spotters joined yet."
                                } else {
                                    "No spotters match \"$searchQuery\""
                                },
                                fontFamily = OutfitDisplayFont,
                                color = InkPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (searchQuery.isBlank()) {
                                    "Share your handle ${userProfile.handle} to connect with friends."
                                } else {
                                    "Clear your query to view all registered spotters."
                                },
                                color = InkMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    if (searchQuery.isNotBlank()) {
                                        viewModel.setPlayerSearchQuery("")
                                    } else {
                                        viewModel.refreshCommunity()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CobaltAccent,
                                    contentColor = PureWhite
                                ),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (searchQuery.isNotBlank()) "Clear Search" else "Refresh Directory",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            } else {
                items(searchResults, key = { it.id }) { player ->
                    PlayerResultCard(
                        player = player,
                        onOpenProfile = { selectedSpotterId = player.id },
                        onRequestFriend = { viewModel.sendFriendRequest(player.id) },
                        onCancelRequest = { viewModel.cancelFriendRequest(player.id) },
                        onAcceptRequest = { viewModel.acceptFriendRequestFromUser(player.id) }
                    )
                }
            }
        } else {
            item {
                ProfileStatusCard(
                    userProfile = userProfile,
                    userWallet = userWallet,
                    authUser = authUser,
                    approximateLocation = approximateLocation,
                    isDeletingAccount = isDeletingAccount,
                    onToggleApproximateLocation = { viewModel.setApproximatePublicLocation(it) },
                    onRequestDeleteAccount = { showDeleteConfirm = true },
                    onOpenPassShop = { viewModel.openPassShop() },
                    onSignOut = onSignOut
                )
            }

            item {
                LeaderboardFiltersCard(
                    selectedCategory = leaderboardCategory,
                    selectedTimeframe = leaderboardTimeframe,
                    onSelectCategory = { viewModel.setLeaderboardCategory(it) },
                    onSelectTimeframe = { viewModel.setLeaderboardTimeframe(it) }
                )
            }

            if (isCommunityLoading && leaderboard.isEmpty()) {
                item {
                    LoadingCommunityCard()
                }
            } else {
                if (leaderboard.size >= 3) {
                    item {
                        Text(
                            text = "PODIUM • ${leaderboardCategory.label.uppercase()} (${leaderboardTimeframe.label.uppercase()})",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkMuted,
                            letterSpacing = 1.0.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    item {
                        PodiumSection(
                            leaderboard = leaderboard,
                            category = leaderboardCategory,
                            onOpenProfile = { userId ->
                                if (userId != viewModel.currentUserId && publicSpotters.any { it.userId == userId }) {
                                    selectedSpotterId = userId
                                }
                            }
                        )
                    }
                }

                item {
                    Text(
                        text = "${leaderboardCategory.label.uppercase()} • ${leaderboardTimeframe.label.uppercase()} (${leaderboard.size})",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkMuted,
                        letterSpacing = 1.0.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(leaderboard, key = { it.userId.ifBlank { "${it.rank}_${it.username}" } }) { entry ->
                    val canInspectSpotter = !entry.isCurrentUser && publicSpotters.any { it.userId == entry.userId }
                    LeaderboardRow(
                        entry = entry,
                        category = leaderboardCategory,
                        canInspect = canInspectSpotter,
                        onClick = {
                            if (canInspectSpotter) {
                                selectedSpotterId = entry.userId
                            }
                        }
                    )
                }

                if (leaderboard.size <= 1 && !isCommunityLoading) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = CardSurface),
                            border = BorderStroke(1.dp, HairlineBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Invite Fellow Spotters",
                                    fontFamily = OutfitDisplayFont,
                                    color = InkPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Share ${userProfile.handle} to compare spots and climb rankings.",
                                    color = InkMuted,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { viewModel.setCommunitySection(CommunitySection.SEARCH) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CobaltAccent,
                                        contentColor = PureWhite
                                    ),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text("Search Spotters", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(30.dp))
        }
    }

    val selectedSpotter = selectedSpotterId?.let { id ->
        publicSpotters.firstOrNull { it.userId == id }
    }
    if (selectedSpotter != null) {
        val spotterSightings = remember(radarSightings, selectedSpotter.userId) {
            radarSightings.filter { it.spotterUserId == selectedSpotter.userId }
        }
        val relationStatus = when {
            friendIds.contains(selectedSpotter.userId) -> FriendRelationStatus.FRIENDS
            incomingRequests.any { it.senderId == selectedSpotter.userId } -> FriendRelationStatus.REQUEST_RECEIVED
            outgoingRequests.any { it.receiverId == selectedSpotter.userId } -> FriendRelationStatus.REQUEST_SENT
            else -> FriendRelationStatus.NONE
        }
        SpotterDetailSheet(
            spotter = selectedSpotter,
            friendStatus = relationStatus,
            sightings = spotterSightings,
            onRequestFriend = { viewModel.sendFriendRequest(selectedSpotter.userId) },
            onCancelRequest = { viewModel.cancelFriendRequest(selectedSpotter.userId) },
            onAcceptRequest = { viewModel.acceptFriendRequestFromUser(selectedSpotter.userId) },
            onRemoveFriend = { viewModel.removeFriend(selectedSpotter.userId) },
            onInspectSighting = { sighting ->
                selectedSpotterId = null
                viewModel.inspectSighting(sighting)
            },
            onDismiss = { selectedSpotterId = null }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { if (!isDeletingAccount) showDeleteConfirm = false },
            containerColor = PureWhite,
            title = {
                Text(
                    text = "Delete Account?",
                    fontFamily = OutfitDisplayFont,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
            },
            text = {
                Text(
                    text = "This permanently deletes your Auto Spotter account, garage vehicles, public Radar sightings, friend connections, and local photos. This action cannot be undone.",
                    color = InkSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    enabled = !isDeletingAccount,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RacingRed,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text("Delete Forever", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    enabled = !isDeletingAccount
                ) {
                    Text("Cancel", color = InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun CommunitySectionTabs(
    selectedSection: CommunitySection,
    standingsCount: Int,
    otherAccountsCount: Int,
    onSelectSection: (CommunitySection) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(PorcelainSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val standingsSelected = selectedSection == CommunitySection.STANDINGS
        Box(
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (standingsSelected) CardSurface else Color.Transparent)
                .border(
                    width = if (standingsSelected) 1.dp else 0.dp,
                    color = if (standingsSelected) HairlineBorder else Color.Transparent,
                    shape = RoundedCornerShape(6.dp)
                )
                .clickable { onSelectSection(CommunitySection.STANDINGS) }
                .testTag("community_tab_standings"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Leaderboard ($standingsCount)",
                fontFamily = OutfitDisplayFont,
                color = if (standingsSelected) InkPrimary else InkMuted,
                fontSize = 13.sp,
                fontWeight = if (standingsSelected) FontWeight.Bold else FontWeight.Medium,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        val searchSelected = selectedSection == CommunitySection.SEARCH
        Box(
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (searchSelected) CardSurface else Color.Transparent)
                .border(
                    width = if (searchSelected) 1.dp else 0.dp,
                    color = if (searchSelected) HairlineBorder else Color.Transparent,
                    shape = RoundedCornerShape(6.dp)
                )
                .clickable { onSelectSection(CommunitySection.SEARCH) }
                .testTag("community_tab_search"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Search Accounts ($otherAccountsCount)",
                fontFamily = OutfitDisplayFont,
                color = if (searchSelected) InkPrimary else InkMuted,
                fontSize = 13.sp,
                fontWeight = if (searchSelected) FontWeight.Bold else FontWeight.Medium,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun LoadingCommunityCard() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SkeletonRowCard()
        SkeletonRowCard()
        SkeletonRowCard()
    }
}

@Composable
private fun LeaderboardFiltersCard(
    selectedCategory: LeaderboardCategory,
    selectedTimeframe: LeaderboardTimeframe,
    onSelectCategory: (LeaderboardCategory) -> Unit,
    onSelectTimeframe: (LeaderboardTimeframe) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("leaderboard_filters_card"),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, HairlineBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "LEADERBOARD CATEGORY",
                color = InkMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LeaderboardCategory.entries.forEach { category ->
                    val selected = category == selectedCategory
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) CobaltAccent else PorcelainSurface)
                            .border(
                                1.dp,
                                if (selected) CobaltAccent else HairlineBorder,
                                RoundedCornerShape(6.dp)
                            )
                            .clickable { onSelectCategory(category) }
                            .padding(horizontal = 12.dp)
                            .testTag("leaderboard_category_${category.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = category.label,
                            color = if (selected) PureWhite else InkSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "TIMEFRAME",
                color = InkMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(PorcelainSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LeaderboardTimeframe.entries.forEach { timeframe ->
                    val selected = timeframe == selectedTimeframe
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) CardSurface else Color.Transparent)
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) HairlineBorder else Color.Transparent,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { onSelectTimeframe(timeframe) }
                            .testTag("leaderboard_timeframe_${timeframe.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = timeframe.label,
                            color = if (selected) CobaltAccent else InkMuted,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerResultCard(
    player: PlayerSearchResult,
    onOpenProfile: () -> Unit,
    onRequestFriend: () -> Unit,
    onCancelRequest: () -> Unit,
    onAcceptRequest: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenProfile)
            .testTag("player_card_${player.id}"),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, HairlineBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                SpotterAvatar(
                    username = player.username,
                    avatarUrl = player.avatarUrl,
                    size = 40.dp
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = player.username,
                        color = InkPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${player.handle} • ${player.rankTitle}",
                        color = InkMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Top: ${player.topCar} • ${player.totalScore} pts • ${player.spotsCount} cars",
                        color = CobaltAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            when (player.friendStatus) {
                FriendRelationStatus.FRIENDS -> {
                    Button(
                        onClick = onOpenProfile,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaltSoft,
                            contentColor = CobaltAccent
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, CobaltAccent.copy(alpha = 0.3f)),
                        modifier = Modifier.testTag("friend_status_${player.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Friends", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                FriendRelationStatus.REQUEST_SENT -> {
                    OutlinedButton(
                        onClick = onCancelRequest,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("requested_friend_${player.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = InkSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Requested", color = InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                FriendRelationStatus.REQUEST_RECEIVED -> {
                    Button(
                        onClick = onAcceptRequest,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaltAccent,
                            contentColor = PureWhite
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("accept_friend_${player.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Accept", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                FriendRelationStatus.NONE -> {
                    Button(
                        onClick = onRequestFriend,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaltAccent,
                            contentColor = PureWhite
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("request_friend_${player.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Request", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatusCard(
    userProfile: UserProfile,
    userWallet: UserWallet,
    authUser: FirebaseUser,
    approximateLocation: Boolean,
    isDeletingAccount: Boolean,
    onToggleApproximateLocation: (Boolean) -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onOpenPassShop: () -> Unit,
    onSignOut: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, HairlineBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (authUser.photoUrl != null) {
                        AsyncImage(
                            model = authUser.photoUrl,
                            contentDescription = "Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, CobaltAccent, RoundedCornerShape(8.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(PorcelainSurface)
                                .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = InkPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = authUser.displayName?.takeIf { it.isNotBlank() } ?: userProfile.username,
                            fontFamily = OutfitDisplayFont,
                            color = InkPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${userProfile.handle} • Rank #${userProfile.globalRank}",
                            color = CobaltAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = userProfile.rankTitle,
                            color = InkMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, RacingRed.copy(alpha = 0.35f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("signout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign Out",
                        tint = RacingRed,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Sign Out", color = RacingRed, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Membership Tier, Daily Snaps & Spot Coins Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(PorcelainSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Stars,
                            contentDescription = null,
                            tint = CobaltAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "FREE TIER",
                            color = InkPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${userWallet.remainingSnapsToday}/${userWallet.totalDailyLimit} snaps left • ${userWallet.coinBalance} Coins",
                        color = InkMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                Button(
                    onClick = onOpenPassShop,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CobaltAccent,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("profile_open_shop_button")
                ) {
                    Text(
                        text = "Snaps & Coins",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val xpProgress = (userProfile.totalScore % 1000) / 1000f
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "LEVEL PROGRESS",
                    color = InkMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                )
                Text(
                    text = "${userProfile.totalScore} TOTAL XP",
                    color = InkPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { xpProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = CobaltAccent,
                trackColor = MistSurface
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
            Spacer(modifier = Modifier.height(10.dp))

            // Privacy & Account Controls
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
                        imageVector = Icons.Default.PrivacyTip,
                        contentDescription = null,
                        tint = CobaltAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Approximate Public Location",
                            color = InkPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Rounds new Radar pins to ~1.1 km (existing pins keep saved coordinates unless deleted)",
                            color = InkMuted,
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
                Switch(
                    checked = approximateLocation,
                    onCheckedChange = onToggleApproximateLocation,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = PureWhite,
                        checkedTrackColor = CobaltAccent
                    ),
                    modifier = Modifier.testTag("approximate_location_switch")
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            val legalContext = LocalContext.current
            fun openExternalLink(url: String) {
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    legalContext.startActivity(intent)
                }.onFailure {
                    Toast.makeText(legalContext, "No browser available to open link.", Toast.LENGTH_SHORT).show()
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = { openExternalLink(AppLinks.PRIVACY_POLICY_URL) },
                        modifier = Modifier.testTag("privacy_policy_link_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = CobaltAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Privacy",
                            color = CobaltAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(
                        onClick = { openExternalLink(AppLinks.TERMS_OF_USE_URL) },
                        modifier = Modifier.testTag("terms_of_use_link_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Gavel,
                            contentDescription = null,
                            tint = CobaltAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Terms",
                            color = CobaltAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                TextButton(
                    onClick = onRequestDeleteAccount,
                    enabled = !isDeletingAccount,
                    modifier = Modifier.testTag("delete_account_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = null,
                        tint = RacingRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isDeletingAccount) "Deleting Account..." else "Delete Account",
                        color = RacingRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun formatLeaderboardMetric(entry: LeaderboardEntry, category: LeaderboardCategory): String {
    return when (category) {
        LeaderboardCategory.POINTS -> "${entry.totalScore} pts"
        LeaderboardCategory.CARS_SNAPPED -> "${entry.totalCars} ${if (entry.totalCars == 1) "car" else "cars"}"
        LeaderboardCategory.UNIQUE_MODELS -> "${entry.uniqueSpots} ${if (entry.uniqueSpots == 1) "model" else "models"}"
        LeaderboardCategory.MAX_HORSEPOWER -> "${entry.topHorsepower} HP"
    }
}

private fun formatLeaderboardSubtitle(entry: LeaderboardEntry, category: LeaderboardCategory): String {
    return when (category) {
        LeaderboardCategory.POINTS -> "${entry.handle} • ${entry.totalCars} cars • ${entry.topCar}"
        LeaderboardCategory.CARS_SNAPPED -> "${entry.handle} • ${entry.totalScore} pts • ${entry.uniqueSpots} models"
        LeaderboardCategory.UNIQUE_MODELS -> "${entry.handle} • ${entry.totalCars} cars • ${entry.totalScore} pts"
        LeaderboardCategory.MAX_HORSEPOWER -> "${entry.handle} • ${entry.topCar}"
    }
}

@Composable
private fun PodiumSection(
    leaderboard: List<LeaderboardEntry>,
    category: LeaderboardCategory,
    onOpenProfile: (String) -> Unit
) {
    if (leaderboard.size < 3) return

    val first = leaderboard.getOrNull(0) ?: return
    val second = leaderboard.getOrNull(1) ?: return
    val third = leaderboard.getOrNull(2) ?: return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CardSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
            .padding(top = 14.dp, start = 12.dp, end = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        PodiumPillar(
            entry = second,
            category = category,
            rank = 2,
            color = SlateAccent,
            height = 90.dp,
            onClick = { onOpenProfile(second.userId) }
        )
        PodiumPillar(
            entry = first,
            category = category,
            rank = 1,
            color = CobaltAccent,
            height = 114.dp,
            onClick = { onOpenProfile(first.userId) }
        )
        PodiumPillar(
            entry = third,
            category = category,
            rank = 3,
            color = InkSecondary,
            height = 78.dp,
            onClick = { onOpenProfile(third.userId) }
        )
    }
}

@Composable
private fun PodiumPillar(
    entry: LeaderboardEntry,
    category: LeaderboardCategory,
    rank: Int,
    color: Color,
    height: Dp,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(94.dp)
            .clickable(enabled = !entry.isCurrentUser, onClick = onClick)
    ) {
        if (!entry.avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = entry.avatarUrl,
                contentDescription = entry.username,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.5.dp, color, RoundedCornerShape(8.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(PorcelainSurface)
                    .border(1.dp, color, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$rank",
                    fontFamily = OutfitDisplayFont,
                    color = color,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = entry.username,
            color = InkPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = formatLeaderboardMetric(entry, category),
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .background(if (rank == 1) CobaltSoft else PorcelainSurface)
                .border(1.dp, HairlineBorder, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun LeaderboardRow(
    entry: LeaderboardEntry,
    category: LeaderboardCategory,
    canInspect: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = canInspect, onClick = onClick)
            .testTag("leaderboard_row_${entry.rank}"),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (entry.isCurrentUser) CobaltSoft else CardSurface
        ),
        border = BorderStroke(
            1.dp,
            if (entry.isCurrentUser) CobaltAccent.copy(alpha = 0.4f) else HairlineBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Text(
                    text = "#${entry.rank}",
                    fontFamily = OutfitDisplayFont,
                    color = if (entry.rank <= 3) CobaltAccent else InkMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    modifier = Modifier.width(30.dp)
                )

                SpotterAvatar(
                    username = entry.username,
                    avatarUrl = entry.avatarUrl,
                    size = 34.dp
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = entry.username,
                            color = InkPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.isCurrentUser) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CobaltAccent)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text("YOU", color = PureWhite, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text(
                        text = formatLeaderboardSubtitle(entry, category),
                        color = InkMuted,
                        fontSize = 11.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (entry.isCurrentUser) CardSurface else PorcelainSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = formatLeaderboardMetric(entry, category),
                        color = if (entry.isCurrentUser) CobaltAccent else InkPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
                if (canInspect) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "View Spotter Garage",
                        tint = InkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotterAvatar(
    username: String,
    avatarUrl: String?,
    size: Dp
) {
    if (!avatarUrl.isNullOrBlank()) {
        AsyncImage(
            model = avatarUrl,
            contentDescription = username,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(6.dp))
                .background(CobaltSoft)
                .border(1.dp, CobaltAccent.copy(alpha = 0.25f), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = username.take(1).uppercase(),
                fontFamily = OutfitDisplayFont,
                color = CobaltAccent,
                fontSize = (size.value * 0.38f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpotterDetailSheet(
    spotter: SpotterProfile,
    friendStatus: FriendRelationStatus,
    sightings: List<RadarSighting>,
    onRequestFriend: () -> Unit,
    onCancelRequest: () -> Unit,
    onAcceptRequest: () -> Unit,
    onRemoveFriend: () -> Unit,
    onInspectSighting: (RadarSighting) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardSurface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    SpotterAvatar(
                        username = spotter.username,
                        avatarUrl = spotter.avatarUrl,
                        size = 48.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = spotter.username,
                            fontFamily = OutfitDisplayFont,
                            color = InkPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp
                        )
                        Text(
                            text = "${spotter.handle} • ${spotter.rankTitle}",
                            color = CobaltAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                when (friendStatus) {
                    FriendRelationStatus.FRIENDS -> {
                        Button(
                            onClick = onRemoveFriend,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaltSoft,
                                contentColor = CobaltAccent
                            ),
                            border = BorderStroke(1.dp, CobaltAccent.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("detail_remove_friend_${spotter.userId}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Friends",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    FriendRelationStatus.REQUEST_SENT -> {
                        OutlinedButton(
                            onClick = onCancelRequest,
                            border = BorderStroke(1.dp, HairlineBorder),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("detail_cancel_request_${spotter.userId}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = InkSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Requested",
                                color = InkSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    FriendRelationStatus.REQUEST_RECEIVED -> {
                        Button(
                            onClick = onAcceptRequest,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaltAccent,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("detail_accept_request_${spotter.userId}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Accept",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    FriendRelationStatus.NONE -> {
                        Button(
                            onClick = onRequestFriend,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaltAccent,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("detail_request_friend_${spotter.userId}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Request",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(PorcelainSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                SpotterStatPill(label = "TOTAL XP", value = "${spotter.totalScore}")
                SpotterStatPill(label = "CARS", value = "${spotter.totalSpotsCount}")
                SpotterStatPill(label = "MODELS", value = "${spotter.uniqueSpotsCount}")
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "SPOTTED GARAGE (${if (sightings.isNotEmpty()) sightings.size else spotter.recentSpots.size})",
                color = InkMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.0.sp,
                style = TextStyle(fontFeatureSettings = "tnum")
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (sightings.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sightings.forEach { sighting ->
                        val car = sighting.carSpot
                        val tierColor = Color(car.rarityTier.colorHex)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onInspectSighting(sighting) },
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = PorcelainSurface),
                            border = BorderStroke(1.dp, HairlineBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${car.year} ${car.make} ${car.model}".trim(),
                                        fontFamily = OutfitDisplayFont,
                                        color = InkPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = InkMuted,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "${car.horsepower} HP • ${car.locationName.ifBlank { "Location Private" }}",
                                            color = InkMuted,
                                            fontSize = 11.sp,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(CardSurface)
                                        .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = car.rarityTier.label.uppercase(),
                                        color = tierColor,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (spotter.recentSpots.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    spotter.recentSpots.forEach { recent ->
                        val tierColor = Color(recent.rarityTier.colorHex)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = PorcelainSurface),
                            border = BorderStroke(1.dp, HairlineBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = recent.carName,
                                        fontFamily = OutfitDisplayFont,
                                        color = InkPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${recent.horsepower} HP • ${recent.locationName.ifBlank { "Location Private" }}",
                                        color = InkMuted,
                                        fontSize = 11.sp,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(CardSurface)
                                        .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = recent.rarityTier.label.uppercase(),
                                        color = tierColor,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(PorcelainSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.DirectionsCar,
                            contentDescription = null,
                            tint = InkMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "This spotter hasn't snapped any cars yet.",
                            color = InkMuted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotterStatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = OutfitDisplayFont,
            color = InkPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        Text(
            text = label,
            color = InkMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp
        )
    }
}
