package com.arduia.expense.feature.logging.capture.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.arduia.expense.feature.logging.R

private const val BYTES_PER_MB = 1024L * 1024L

/** Whole megabytes, rounded, never 0 for a non-empty file. */
fun megabytes(bytes: Long): Long = if (bytes <= 0) 0 else maxOf(1, (bytes + BYTES_PER_MB / 2) / BYTES_PER_MB)

@Composable
fun sizeLabel(bytes: Long): String = stringResource(R.string.ai_size_mb, megabytes(bytes).toString())
