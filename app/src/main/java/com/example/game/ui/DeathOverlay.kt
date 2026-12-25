package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.core.AppLanguage
import com.example.game.core.GameStrings
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.BronzeBorderBright
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonVital
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.MoonIvory
import com.example.ui.theme.ParchmentGold

@Composable
fun DeathOverlay(
    language: AppLanguage = AppLanguage.PT_BR,
    onRespawn: () -> Unit,
    onMainMenu: () -> Unit,
) {
    BackHandler {}
    val strings = GameStrings.forLanguage(language)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(CrimsonDark.copy(alpha = 0.62f), AbyssBlack.copy(alpha = 0.94f)),
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        OrnamentalPanel(
            borderColor = BronzeBorderBright,
            accentGlow = CrimsonVital,
            gemColor = EchoCyan,
            backgroundAlpha = 0.96f,
            cornerLength = 16.dp,
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth(0.88f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = strings.deathTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 18.sp,
                        letterSpacing = 3.2.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ParchmentGold,
                    textAlign = TextAlign.Center,
                )
                Box(
                    modifier = Modifier.size(84.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(CrimsonVital.copy(alpha = 0.36f), Color.Transparent),
                                center = c,
                                radius = size.minDimension * 0.52f,
                            ),
                            radius = size.minDimension * 0.52f,
                            center = c,
                        )
                    }
                    Image(
                        painter = painterResource(R.drawable.spr_death_crest),
                        contentDescription = strings.deathTitle,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(68.dp),
                    )
                }
                Text(
                    text = strings.deathSubtitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MoonIvory,
                    textAlign = TextAlign.Center,
                )
                RunicDivider(
                    color = BronzeBorder.copy(alpha = 0.85f),
                    centerColor = CrimsonVital,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
                Spacer(modifier = Modifier.height(2.dp))
                OrnamentalButton(
                    text = strings.deathRespawn,
                    onClick = onRespawn,
                    variant = OrnamentalButtonVariant.PRIMARY,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "death_respawn_button",
                )
                OrnamentalButton(
                    text = strings.pauseMainMenu,
                    onClick = onMainMenu,
                    variant = OrnamentalButtonVariant.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "death_menu_button",
                )
            }
        }
    }
}

