package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.firebase.GoogleSignInButton
import com.example.ui.components.DiaryDivider
import com.example.ui.components.PixelBowIcon
import com.example.ui.components.PixelCherryIcon
import com.example.ui.components.PixelComputerIcon
import com.example.ui.components.PixelDiaryWindowCard
import com.example.ui.components.PixelFlowerIcon
import com.example.ui.components.PixelHeartIcon
import com.example.ui.components.PixelTagBadge
import com.example.ui.components.diaryPixelBackground
import com.example.ui.theme.DancingScriptFamily
import com.example.ui.theme.journalColors

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .diaryPixelBackground()
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PixelCherryIcon(size = 15.dp, cherryColor = MaterialTheme.colorScheme.onBackground)
                PixelHeartIcon(size = 13.dp, tint = MaterialTheme.journalColors.pixelWhite, highlight = MaterialTheme.colorScheme.onBackground)
                PixelBowIcon(ribbonColor = MaterialTheme.journalColors.pixelWhite, knotColor = MaterialTheme.colorScheme.onBackground)
                PixelHeartIcon(size = 13.dp, tint = MaterialTheme.journalColors.pixelWhite, highlight = MaterialTheme.colorScheme.onBackground)
                PixelFlowerIcon(size = 15.dp, petalColor = MaterialTheme.journalColors.pixelWhite, outlineColor = MaterialTheme.colorScheme.onBackground)
            }
            Spacer(Modifier.height(10.dp))
            PixelTagBadge(text = "DIGITAL DIARY • OS 2.0", showHeart = true)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Soft & Hotter",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = "your bubblegum pink pixel diary",
                fontFamily = DancingScriptFamily,
                fontSize = 24.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(20.dp))

            PixelDiaryWindowCard(
                title = "DIARY_LOGIN.EXE",
                icon = { PixelComputerIcon(size = 16.dp) },
                headerColor = MaterialTheme.journalColors.strawberryContainer,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                val context = LocalContext.current
                val heroRequest = remember(context) {
                    ImageRequest.Builder(context)
                        .data(R.drawable.img_journal_hero)
                        .size(900, 500)
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = heroRequest,
                    contentDescription = "Soft & Hotter digital journal illustration",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.5.dp, MaterialTheme.journalColors.cottonCandyBorder, RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.height(14.dp))
                DiaryDivider()
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Faith, daily habits, self-care, movement, study goals, and Mimi — softly organized in your own pink digital world.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                GoogleSignInButton(
                    onAuthSuccess = {
                        errorMessage = null
                        onAuthSuccess()
                    },
                    onAuthError = { msg -> errorMessage = msg }
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Your diary pages and progress stay private to your Google account.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
