package com.example.libraryapp.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.libraryapp.data.pagination.PaginationState

fun <T, F> LazyListScope.paginationBottomItem(
    pagination: PaginationState<T, F>,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit
) {
    if (!pagination.hasNextPage && !pagination.isLoadingMore && pagination.paginationError == null) {
        return
    }

    item(key = "pagination-bottom") {
        LaunchedEffect(
            pagination.currentPage,
            pagination.nextPage,
            pagination.isLoading,
            pagination.isLoadingMore,
            pagination.paginationError
        ) {
            if (
                pagination.hasNextPage &&
                !pagination.isLoading &&
                !pagination.isRefreshing &&
                !pagination.isLoadingMore &&
                pagination.paginationError == null
            ) {
                onLoadMore()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when {
                pagination.isLoadingMore -> CircularProgressIndicator()
                pagination.paginationError != null -> {
                    Text(
                        text = pagination.paginationError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(onClick = onRetry) {
                        Text("Bandyti dar karta")
                    }
                }
            }
        }
    }
}
