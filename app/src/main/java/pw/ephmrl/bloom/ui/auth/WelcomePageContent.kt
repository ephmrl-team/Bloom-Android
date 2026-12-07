package pw.ephmrl.bloom.ui.auth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun WelcomePageContent(page: Int) {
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
            text = welcomePageTitleText(page),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = stringResource(welcomePageSubtitle(page)),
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
                painter = painterResource(welcomePageIcon(page)),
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
