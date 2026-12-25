package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.boss.BellkeeperBoss
import com.example.game.core.AppLanguage
import com.example.game.core.GameStrings
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.BelfryViolet
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EmberGold
import com.example.ui.theme.MoonIvory

@Composable
fun BossVictoryOverlay(
    bossId: String? = null,
    language: AppLanguage = AppLanguage.PT_BR,
    onContinueExploring: () -> Unit,
    onMainMenu: () -> Unit,
) {
    BackHandler(onBack = onContinueExploring)
    val strings = GameStrings.forLanguage(language)
    val isBellkeeper = bossId == BellkeeperBoss.BOSS_ID
    val accent = if (isBellkeeper) BelfryViolet else EmberGold

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.22f), AbyssBlack.copy(alpha = 0.86f)),
                )
            )
            .clickable(enabled = true, onClick = {})
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        OrnamentalPanel(
            borderColor = accent.copy(alpha = 0.92f),
            accentGlow = accent,
            gemColor = if (isBellkeeper) BelfryViolet else EchoCyan,
            backgroundAlpha = 0.95f,
            modifier = Modifier
                .widthIn(max = 448.dp)
                .fillMaxWidth(0.90f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                EchoesIcon(
                    kind = EchoesIconKind.BOSS_CROWN,
                    modifier = Modifier.size(38.dp),
                    tint = accent,
                )
                Text(
                    text = strings.bossVictoryEyebrow,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 3.sp),
                    color = EchoCyan,
                )
                Text(
                    text = if (isBellkeeper) strings.bossBellkeeperVictoryTitle else strings.bossGuardianVictoryTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 3.2.sp),
                    color = accent,
                    textAlign = TextAlign.Center,
                )
                RunicDivider(
                    color = accent.copy(alpha = 0.72f),
                    centerColor = EchoCyan,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                Text(
                    text = if (isBellkeeper) strings.bossBellkeeperVictoryReward else strings.bossGuardianVictoryReward,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MoonIvory,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                OrnamentalButton(
                    text = strings.bossVictoryContinue,
                    onClick = onContinueExploring,
                    variant = OrnamentalButtonVariant.GOLD,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "boss_victory_continue_button",
                )
                OrnamentalButton(
                    text = strings.pauseMainMenu,
                    onClick = onMainMenu,
                    variant = OrnamentalButtonVariant.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "boss_victory_menu_button",
                )
            }
        }
    }
}
