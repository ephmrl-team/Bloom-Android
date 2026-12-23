package pw.ephmrl.bloom.ui.auth

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import pw.ephmrl.bloom.ui.components.BloomGlassScope
import pw.ephmrl.bloom.ui.components.rememberReducedMotion

private const val PAGE_COUNT = 4
private const val AUTO_SCROLL_MILLIS = 5_000L

@Composable
fun AuthWelcomeScreen(
    onAuthorize: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val reduceMotion = rememberReducedMotion()

    LaunchedEffect(pagerState, reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        while (true) {
            delay(AUTO_SCROLL_MILLIS)
            if (pagerState.isScrollInProgress) continue
            val next = pagerState.currentPage + 1
            if (next < PAGE_COUNT) pagerState.animateScrollToPage(next) else pagerState.scrollToPage(0)
        }
    }

    BloomGlassScope(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = { WelcomeBottomBar(onAuthorize = onAuthorize) },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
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
                    PageIndicator(pagerState.currentPage, PAGE_COUNT)
                    Spacer(Modifier.height(innerPadding.calculateBottomPadding() + 8.dp))
                }
            }
        }
    }
}
