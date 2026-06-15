package net.rcdevgames.billingwaw.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun OnboardingIndicator(
    totalSlides: Int,
    currentSlide: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (i in 1..totalSlides) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .then(
                        if (i == currentSlide) {
                            Modifier.background(Color(0xFF1976D2))
                        } else if (i < currentSlide) {
                            Modifier.background(Color(0xFF90CAF9))
                        } else {
                            Modifier.border(2.dp, Color(0xFFBDBDBD), CircleShape)
                        }
                    )
            )
        }
    }
}
