package com.example.game.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.theme.AshGrey
import com.example.ui.theme.BronzeBorder
import com.example.ui.theme.BronzeBorderBright
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrimsonVital
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.MoonIvory

@Composable
fun DeathOverlay(
    language: AppLanguage = AppLanguage.PT_BR,
    onRespawn: () -> Unit,
    onMainMenu: () -> Unit,
) {
    val strings = GameStrings.forLanguage(language)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(CrimsonDark.copy(alpha = 0.62f), AbyssBlack.copy(alpha = 0.93f)),
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(388.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xF515131B), Color(0xFA08090F)),
                    )
                )
                .border(1.8.dp, BronzeBorderBright, RoundedCornerShape(10.dp))
                .padding(4.dp)
                .border(0.9.dp, CrimsonVital.copy(alpha = 0.45f), RoundedCornerShape(7.dp)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = strings.deathTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 18.sp,
                        letterSpacing = 3.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = BronzeBorderBright,
                    textAlign = TextAlign.Center,
                )
                Image(
                    painter = painterResource(R.drawable.spr_death_crest),
                    contentDescription = strings.deathTitle,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(68.dp),
                )
                Text(
                    text = strings.deathSubtitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MoonIvory,
                    textAlign = TextAlign.Center,
                )
                RunicDivider(
                    color = BronzeBorder.copy(alpha = 0.72f),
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

