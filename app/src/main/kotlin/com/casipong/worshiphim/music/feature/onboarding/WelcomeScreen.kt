package com.casipong.worshiphim.music.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.casipong.worshiphim.music.feature.home.AmbientRefractionBackdrop

@Composable
fun WelcomeScreen(
    onStartWorshipping: () -> Unit,
    onPreviewLightMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allStyles = remember {
        listOf(
            "Contemporary Praise",
            "Gospel & Choir",
            "Sunday Anthems",
            "Timeless Hymns",
            "Acoustic Devotion",
            "Soaking & Prayer",
            "Instrumental"
        )
    }
    var selectedStyles by remember {
        mutableStateOf(
            setOf("Contemporary Praise", "Gospel & Choir", "Timeless Hymns")
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AmbientRefractionBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            WelcomeHeroHeader(modifier = Modifier.padding(top = 12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                WorshipStylePickerCard(
                    styles = allStyles,
                    selectedStyles = selectedStyles,
                    onToggleStyle = { styleName ->
                        selectedStyles = if (styleName in selectedStyles) {
                            selectedStyles - styleName
                        } else {
                            selectedStyles + styleName
                        }
                    }
                )
                LosslessQualityQuickPickCard()
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(12.dp, CircleShape)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onStartWorshipping)
                        .padding(vertical = 15.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Start Worshipping",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }

                Text(
                    text = "Preview Light Mode (Alabaster)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onPreviewLightMode)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }
}
