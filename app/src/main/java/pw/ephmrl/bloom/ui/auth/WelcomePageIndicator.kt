package pw.ephmrl.bloom.ui.auth

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun PageIndicator(currentPage: Int, pageCount: Int) {
    LinearProgressIndicator(
        progress = { (currentPage + 1) / pageCount.toFloat() },
        modifier = Modifier
            .padding(vertical = 12.dp)
            .width(160.dp),
    )
}
