package com.fams.app.ui.screens.auth

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fams.app.R
import com.fams.app.ui.i18n.AppLanguage
import com.fams.app.ui.i18n.LocalAppSettings
import kotlinx.coroutines.launch

private data class OnboardPage(
    val icon: ImageVector?,
    val title: String,
    val body: String
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val settings = LocalAppSettings.current
    val am = settings.language == AppLanguage.AMHARIC
    val pages = if (am) amharicPages else englishPages
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val last = pagerState.currentPage == pages.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                LanguageChip("EN", settings.language == AppLanguage.ENGLISH) {
                    settings.onLanguageChange(AppLanguage.ENGLISH)
                }
                LanguageChip("አማ", settings.language == AppLanguage.AMHARIC) {
                    settings.onLanguageChange(AppLanguage.AMHARIC)
                }
            }
            TextButton(onClick = onFinished) { Text(if (am) "ዝለል" else "Skip") }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { index ->
            PageBody(pages[index], showLogo = index == 0)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            pages.indices.forEach { i ->
                val active = i == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (active) 22.dp else 8.dp, 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                        )
                )
            }
        }

        Button(
            onClick = {
                if (last) onFinished()
                else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                if (last) if (am) "ጀምር" else "Get started"
                else if (am) "ቀጣይ" else "Next",
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PageBody(page: OnboardPage, showLogo: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (showLogo) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Image(
                    painter = painterResource(R.drawable.fams_logo),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(120.dp).padding(12.dp)
                )
            }
        } else if (page.icon != null) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Icon(
                    page.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(28.dp).size(56.dp)
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        Text(
            page.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(12.dp))
        Text(
            page.body,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LanguageChip(label: String, selected: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(
            label,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

private val englishPages = listOf(
    OnboardPage(null, "Welcome to FAMS", "One campus app for coordinators, teachers, students, and class reps at Debre Birhan University."),
    OnboardPage(Icons.Outlined.CalendarMonth, "Your day, already planned", "See your timetable, check in with a QR code, and follow attendance without guesswork."),
    OnboardPage(Icons.Outlined.School, "Stay on track", "Grades, deadlines, placement, and chat stay with you — in English or Amharic, even offline.")
)

private val amharicPages = listOf(
    OnboardPage(null, "እንኳን ወደ FAMS በደህና መጡ", "ለአስተባባሪ፣ መምህር፣ ተማሪ እና የክፍል ተወካይ የተዘጋጀ የደብረ ብርሃን ዩኒቨርሲቲ መተግበሪያ።"),
    OnboardPage(Icons.Outlined.QrCodeScanner, "የዕለቱ መርሃ ግብር", "የክፍል ሰዓት ይመልከቱ፣ በQR ይገኙ፣ እና መገኘትዎን በቀላሉ ይከታተሉ።"),
    OnboardPage(Icons.Outlined.School, "ትምህርትዎን ይከታተሉ", "ውጤት፣ የጊዜ ገደብ፣ ምደባ እና መልእክት — በአማርኛ ወይም በእንግሊዝኛ፣ ከመስመር ውጭም።")
)
