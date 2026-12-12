package com.itos.coui.demo

import android.os.Build
import android.text.format.DateUtils
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.progressbar.CouiConicProgressRenderer
import com.itos.coui.progressbar.ProgressBar

@Composable
internal fun ProgressBarSample() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        EffectText(stringResource(R.string.requires_api_33))
        return
    }
    val progress = rememberSaveable { mutableFloatStateOf(.35f) }
    var playing by rememberSaveable { mutableStateOf(true) }
    var seekable by rememberSaveable { mutableStateOf(true) }
    var conicLight by rememberSaveable { mutableStateOf(true) }
    var progressScale by rememberSaveable { mutableFloatStateOf(1.5f) }
    var backgroundScale by rememberSaveable { mutableFloatStateOf(1f) }
    var buffered by rememberSaveable { mutableFloatStateOf(.65f) }
    val title = stringResource(R.string.progress_bar_title)
    val durationSeconds = 180L
    LaunchedEffect(playing) {
        if (playing) {
            var previous = withFrameNanos { it }
            while (progress.floatValue < 1f) {
                val frame = withFrameNanos { it }
                progress.floatValue =
                    (progress.floatValue + (frame - previous) / (durationSeconds * 1_000_000_000f)).coerceAtMost(1f)
                previous = frame
            }
            playing = false
        }
    }
    ProgressBarCard(
        progress = { progress.floatValue },
        buffered = buffered,
        playing = playing,
        seekable = seekable,
        conicLight = conicLight,
        progressScale = progressScale,
        backgroundScale = backgroundScale,
        title = title,
        durationSeconds = durationSeconds,
        onSeek = { progress.floatValue = it },
    )
    Group {
        DemoSwitchPreference(
            title = stringResource(R.string.glow_progress_playing),
            checked = playing,
            onCheckedChange = {
                if (it && progress.floatValue >= 1f) progress.floatValue = 0f
                playing = it
            },
        )
        Divider()
        DemoSwitchPreference(
            title = stringResource(R.string.glow_progress_seekable),
            checked = seekable,
            onCheckedChange = { seekable = it },
        )
        Divider()
        DemoSwitchPreference(
            title = stringResource(R.string.progress_bar_conic_light),
            checked = conicLight,
            onCheckedChange = { conicLight = it },
        )
    }
    Group {
        DemoSliderPreference(
            title = stringResource(R.string.progress_bar_progress_scale),
            value = progressScale,
            onValueChange = { progressScale = it },
            valueRange = 1f..3f,
            valueText = "%.1f×".format(progressScale),
        )
        Divider()
        DemoSliderPreference(
            title = stringResource(R.string.progress_bar_background_scale),
            value = backgroundScale,
            onValueChange = { backgroundScale = it },
            valueRange = 1f..5f,
            valueText = "%.1f×".format(backgroundScale),
        )
        Divider()
        DemoSliderPreference(
            title = stringResource(R.string.progress_bar_buffered),
            value = buffered,
            onValueChange = { buffered = it },
            valueText = "${(buffered * 100).toInt()}%",
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun ProgressBarCard(
    progress: () -> Float,
    buffered: Float,
    playing: Boolean,
    seekable: Boolean,
    conicLight: Boolean,
    progressScale: Float,
    backgroundScale: Float,
    title: String,
    durationSeconds: Long,
    onSeek: (Float) -> Unit,
) {
    val rendering = remember(conicLight) {
        runCatching { CouiConicProgressRenderer().also { if (conicLight) it.prepareCone() } }
    }
    val renderer = rendering.getOrNull()
    if (renderer == null) {
        val failure = checkNotNull(rendering.exceptionOrNull())
        EffectText(
            stringResource(R.string.renderer_error, failure.message ?: failure.javaClass.simpleName),
            color = MaterialTheme.colorScheme.error,
        )
        return
    }
    val durationText = remember(durationSeconds) { DateUtils.formatElapsedTime(durationSeconds) }
    Column(
        Modifier.padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF202343))
            .padding(horizontal = 20.dp, vertical = 7.dp),
    ) {
        ProgressBar(
            modifier = Modifier.fillMaxWidth().height(48.dp).semantics { contentDescription = title },
            progress = progress(),
            bufferedProgress = buffered,
            playing = playing,
            onSeek = if (seekable) onSeek else null,
            showConicLight = conicLight,
            renderer = renderer,
            color = Color(0xFF81A2FF),
            progressEnlargeScale = progressScale,
            backgroundEnlargeScale = backgroundScale,
            elapsedText = { fraction -> DateUtils.formatElapsedTime((fraction * durationSeconds).toLong()) },
            durationText = durationText,
        )
    }
}
