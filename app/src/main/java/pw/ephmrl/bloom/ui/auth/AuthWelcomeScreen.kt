package pw.ephmrl.bloom.ui.auth

import android.provider.Settings
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import pw.ephmrl.bloom.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val PAGE_COUNT = 4
private const val AUTO_SCROLL_MILLIS = 5_000L

@Composable
fun AuthWelcomeScreen(
    onAuthorized: () -> Unit,
    onNoAccount: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val reduceMotion = rememberReducedMotion()
    var showMnemonicSheet by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState, reduceMotion, showMnemonicSheet) {
        if (reduceMotion || showMnemonicSheet) return@LaunchedEffect
        while (true) {
            delay(AUTO_SCROLL_MILLIS)
            if (pagerState.isScrollInProgress) continue
            val next = pagerState.currentPage + 1
            if (next < PAGE_COUNT) {
                pagerState.animateScrollToPage(next)
            } else {
                pagerState.scrollToPage(0)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
        bottomBar = {
            WelcomeBottomBar(
                onAuthorize = { showMnemonicSheet = true },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { page ->
                WelcomePageContent(page)
            }

            PageIndicator(pagerState.currentPage)
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showMnemonicSheet) {
        AuthMnemonicSheet(
            onDismiss = { showMnemonicSheet = false },
            onAuthorize = {
                showMnemonicSheet = false
                onAuthorized()
            },
            onNoAccount = {
                showMnemonicSheet = false
                onNoAccount()
            },
        )
    }
}

@Composable
private fun WelcomePageContent(page: Int) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (page == 0) {
            LogoCard()
        } else {
            FeatureCard(page)
        }

        Spacer(Modifier.height(32.dp))

        Text(
            text = pageTitleText(page),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = stringResource(pageSubtitle(page)),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 340.dp),
        )
    }
}

@Composable
private fun LogoCard() {
    Surface(
        modifier = Modifier.size(180.dp),
        shape = RoundedCornerShape(40.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            BloomMark(
                modifier = Modifier.size(108.dp),
                petalColor = MaterialTheme.colorScheme.onPrimaryContainer,
                centerColor = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun FeatureCard(page: Int) {
    val container = when (page) {
        1 -> MaterialTheme.colorScheme.primaryContainer
        2 -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val content = when (page) {
        1 -> MaterialTheme.colorScheme.onPrimaryContainer
        2 -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onTertiaryContainer
    }

    Surface(
        modifier = Modifier.size(180.dp),
        shape = RoundedCornerShape(40.dp),
        color = container,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .clip(CircleShape)
                    .background(content.copy(alpha = 0.10f)),
            )
            Icon(
                painter = painterResource(pageIcon(page)),
                contentDescription = null,
                modifier = Modifier.size(84.dp),
                tint = content,
            )
        }
    }
}

@Composable
private fun BloomMark(
    modifier: Modifier,
    petalColor: Color,
    centerColor: Color,
) {
    Canvas(modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val petalRadius = radius * 0.29f
        val orbit = radius * 0.52f

        repeat(6) { index ->
            val angle = index * PI / 3.0 - PI / 2.0
            drawCircle(
                color = petalColor,
                radius = petalRadius,
                center = Offset(
                    center.x + (orbit * cos(angle)).toFloat(),
                    center.y + (orbit * sin(angle)).toFloat(),
                ),
            )
        }

        drawCircle(
            color = centerColor,
            radius = radius * 0.18f,
            center = center,
        )
    }
}

@Composable
private fun PageIndicator(currentPage: Int) {
    Row(
        modifier = Modifier.padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(PAGE_COUNT) { index ->
            val selected = currentPage == index
            val width by animateDpAsState(
                targetValue = if (selected) 24.dp else 8.dp,
                animationSpec = tween(220),
                label = "pageIndicatorWidth",
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    ),
            )
        }
    }
}

@Composable
private fun WelcomeBottomBar(
    onAuthorize: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_lock),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.auth_encrypted),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = onAuthorize,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = CircleShape,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_key),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.auth_authorize),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f || Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.TRANSITION_ANIMATION_SCALE,
            1f,
        ) == 0f
    }
}

@Composable
private fun pageTitleText(page: Int): AnnotatedString {
    if (page != 0) return AnnotatedString(stringResource(pageTitle(page)))

    val title = stringResource(R.string.auth_intro_title)
    val bloomStart = title.indexOf("Bloom")
    return buildAnnotatedString {
        append(title)
        if (bloomStart >= 0) {
            addStyle(
                style = SpanStyle(fontWeight = FontWeight.Black),
                start = bloomStart,
                end = title.length,
            )
        }
    }
}

private fun pageTitle(page: Int): Int = when (page) {
    0 -> R.string.auth_intro_title
    1 -> R.string.auth_encryption_title
    2 -> R.string.auth_conversations_title
    else -> R.string.auth_always_title
}

private fun pageSubtitle(page: Int): Int = when (page) {
    0 -> R.string.auth_intro_subtitle
    1 -> R.string.auth_encryption_subtitle
    2 -> R.string.auth_conversations_subtitle
    else -> R.string.auth_always_subtitle
}

private fun pageIcon(page: Int): Int = when (page) {
    1 -> R.drawable.ic_lock
    2 -> R.drawable.ic_chat
    else -> R.drawable.ic_cloud
}
