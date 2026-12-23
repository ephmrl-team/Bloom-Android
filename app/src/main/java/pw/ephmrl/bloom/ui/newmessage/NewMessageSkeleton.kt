package pw.ephmrl.bloom.ui.newmessage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.ui.components.SkeletonBox

@Composable
internal fun NewMessageSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .clearAndSetSemantics { },
    ) {
        repeat(10) {
            NewMessageSkeletonRow()
        }
    }
}

@Composable
private fun NewMessageSkeletonRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkeletonBox(modifier = Modifier.size(48.dp))
        Spacer(Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SkeletonBox(
                modifier = Modifier
                    .widthIn(max = 180.dp)
                    .fillMaxWidth()
                    .height(16.dp),
            )
            SkeletonBox(
                modifier = Modifier
                    .widthIn(max = 120.dp)
                    .fillMaxWidth()
                    .height(14.dp),
            )
        }
    }
}
