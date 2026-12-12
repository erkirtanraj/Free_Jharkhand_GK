package com.example.features.onboarding

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.StringsProvider
import com.example.models.AppLanguage
import com.example.widgets.LanguageSelectorPill
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val icon: ImageVector,
    val titleEn: String,
    val titleHi: String,
    val descEn: String,
    val descHi: String,
    val badge: String
)

@Composable
fun OnboardingScreen(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onFinish: () -> Unit
) {
    val strings = StringsProvider.forLanguage(language)
    val pages = listOf(
        OnboardingPage(
            icon = Icons.Filled.CloudOff,
            titleEn = "100% Offline Jharkhand GK",
            titleHi = "100% ऑफ़लाइन झारखंड सामान्य ज्ञान",
            descEn = "Study anywhere across Jharkhand with zero internet required. Complete bilingual question bank covering History, Geography, Polity, Economy, Culture & all 24 Districts.",
            descHi = "बिना इंटरनेट कहीं भी पढ़ाई करें। इतिहास, भूगोल, राजव्यवस्था, अर्थव्यवस्था, संस्कृति और सभी 24 जिलों का संपूर्ण द्विभाषी प्रश्न बैंक।",
            badge = "No Login Required"
        ),
        OnboardingPage(
            icon = Icons.Filled.Timer,
            titleEn = "Real Exam Mock Simulator",
            titleHi = "असली परीक्षा जैसा मॉक टेस्ट",
            descEn = "Challenge yourself with 10-question Daily Quizzes, 20-question Drills, and 50 & 100-question JPSC/JSSC Mock Tests with timer, negative marking, and zero ads during tests.",
            descHi = "10 प्रश्नों का दैनिक क्विज़, 20 प्रश्नों का अभ्यास और 50 व 100 प्रश्नों के मॉक टेस्ट—टाइमर, नकारात्मक अंकन और टेस्ट के दौरान विज्ञापन-मुक्त अनुभव।",
            badge = "JPSC • JSSC CGL • JTET"
        ),
        OnboardingPage(
            icon = Icons.Filled.MenuBook,
            titleEn = "Study Notes, PDFs & Streaks",
            titleHi = "अध्ययन नोट्स, PDF और दैनिक स्ट्रीक",
            descEn = "Revise CNT/SPT Acts, tribal revolts, and welfare schemes with topic-wise notes, built-in offline PDF guides, bookmarks, and local score analytics.",
            descHi = "CNT/SPT कानून, आदिवासी विद्रोह और सरकारी योजनाओं के ऑफ़लाइन नोट्स, बिल्ट-इन PDF व्यूअर, बुकमार्क और स्कोर विश्लेषण।",
            badge = "Built-in Offline PDF Reader"
        )
    )

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LanguageSelectorPill(current = language, onSelect = onLanguageChange)
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text(strings.onboardingSkip)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Hero Artwork
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_onboarding_study_1795108349314),
                    contentDescription = "Jharkhand study illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { index ->
                val page = pages[index]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = page.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = page.badge,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = StringsProvider.pick(language, page.titleHi, page.titleEn),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = when (language) {
                            AppLanguage.HINDI -> page.descHi
                            AppLanguage.ENGLISH -> page.descEn
                            AppLanguage.BILINGUAL -> "${page.descHi}\n\n${page.descEn}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Indicator Dots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pages.size) { i ->
                    val selected = pagerState.currentPage == i
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(8.dp)
                            .width(if (selected) 26.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                    )
                }
            }

            val isLast = pagerState.currentPage == pages.lastIndex
            Button(
                onClick = {
                    if (isLast) {
                        onFinish()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_primary_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (isLast) strings.onboardingStart else strings.onboardingNext,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null
                )
            }
        }
    }
}
