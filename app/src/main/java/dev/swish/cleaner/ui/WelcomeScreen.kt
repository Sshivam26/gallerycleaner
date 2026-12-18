package dev.swish.cleaner.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun WelcomeScreen(
    permissionDenied: Boolean,
    onCleanGallery: () -> Unit,
    onTryDemo: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = scheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            HeroCards(Modifier.weight(1f))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Swish", style = MaterialTheme.typography.displayLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Swipe through your photos. Left to delete, right to keep, up to move.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = scheme.onSurfaceVariant,
                )
                Text(
                    "Everything stays on your phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
                if (permissionDenied) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Photo access is needed to clean your gallery. Allow it in Settings, or try the demo.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = scheme.error,
                    )
                }
                Spacer(Modifier.height(28.dp))
                Button(onClick = onCleanGallery, modifier = Modifier.fillMaxWidth().height(58.dp)) {
                    Text("Clean my gallery", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onTryDemo) { Text("Try with demo photos") }
            }
        }
    }
}

/** Three plain cards that drift gently, as a quiet logo. */
@Composable
private fun HeroCards(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "hero")
    val sway by transition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(3200), RepeatMode.Reverse),
        label = "sway",
    )
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        listOf(-1, 0, 1).forEachIndexed { i, side ->
            Card(
                modifier = Modifier
                    .size(width = 168.dp, height = 224.dp)
                    .graphicsLayer {
                        rotationZ = side * 9f + sway * (if (side == 0) 0.3f else side.toFloat())
                        translationX = side * 42.dp.toPx()
                        translationY = if (side == 0) -10.dp.toPx() else 8.dp.toPx()
                    },
                shape = MaterialTheme.shapes.extraLarge,
                elevation = CardDefaults.cardElevation(0.dp),
            ) {
                DemoArt(seed = 11 + i * 53)
            }
        }
    }
}
