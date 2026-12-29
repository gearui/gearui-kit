package com.gearui.components.video

import androidx.compose.runtime.Composable
import com.tencent.kuikly.compose.extension.MakeKuiklyComposeNode
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.core.views.VideoPlayControl
import com.tencent.kuikly.core.views.VideoView

/** Aspect-fit native playback surface. Setting [playing] to false stops playback. */
@Composable
fun Video(src: String, playing: Boolean, modifier: Modifier = Modifier) {
    val control = if (playing) VideoPlayControl.PLAY else VideoPlayControl.STOP
    MakeKuiklyComposeNode<VideoView>(
        factory = { VideoView() },
        modifier = modifier,
        viewInit = {
            getViewAttr().run {
                src(src)
                resizeModeToContain()
                playControl(control)
            }
        },
        viewUpdate = {
            it.getViewAttr().run {
                src(src)
                playControl(control)
            }
        },
    )
}
