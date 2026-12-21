package com.mustafakoceerr.moviecompass.feature.details.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.mustafakoceerr.moviecompass.core_ui.component.loading.ShimmerBrush

/**
 * A placeholder Composable that displays a skeleton layout for the Movie Details screen.
 *
 * Architectural Note:
 * This component provides a better user experience during initial data loading than a simple
 * spinner. It mimics the final layout of the `TitleDetailsContent`, which prevents jarring
 * content shifts when the data arrives. It is a "dumb" component that reuses the
 * centralized `ShimmerBrush` from the `:core_ui` module to ensure a consistent loading
 * animation style across the application.
 */
@Composable
fun TitleDetailsSkeleton() {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        // Hero Section Skeleton
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .background(ShimmerBrush())
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Stats Section Skeleton
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(100.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ShimmerBrush())
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Overview/Genres Skeleton
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .height(24.dp)
                    .fillMaxWidth(0.4f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ShimmerBrush())
            )
            Box(
                modifier = Modifier
                    .height(150.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ShimmerBrush())
            )
        }
    }
}