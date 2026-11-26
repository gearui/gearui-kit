package com.gearui.sample.examples.bottomnavbar

import com.gearui.components.icon.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gearui.components.bottomnavbar.BottomNavBar
import com.gearui.components.bottomnavbar.BottomNavItem
import com.gearui.components.bottomnavbar.BottomNavAction
import com.gearui.components.bottomnavbar.rememberHideOnScroll
import com.gearui.components.picker.Picker
import com.gearui.components.button.Button
import com.gearui.components.button.ButtonShape
import com.gearui.components.button.ButtonTheme
import com.gearui.components.button.ButtonType
import com.gearui.foundation.layout.Spacing
import com.gearui.foundation.primitives.GearLazyColumn
import com.tencent.kuikly.compose.foundation.background
import com.tencent.kuikly.compose.foundation.layout.*
import com.tencent.kuikly.compose.foundation.lazy.rememberLazyListState
import com.tencent.kuikly.compose.foundation.lazy.items
import com.tencent.kuikly.compose.ui.Alignment
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.draw.clip
import com.gearui.components.icon.Icons
import com.gearui.foundation.primitives.Text
import com.gearui.sample.config.ComponentInfo
import com.gearui.sample.pages.ExamplePage
import com.gearui.sample.pages.ExampleSection
import com.gearui.sample.pages.SectionSurface
import com.gearui.theme.Theme

private val BASIC_LABELS = mapOf("messages" to "消息", "contacts" to "通讯录", "me" to "我")

@Composable
fun BottomNavBarExample(
    component: ComponentInfo,
    onBack: () -> Unit
) {
    val colors = Theme.colors

    ExamplePage(
        component = component,
        onBack = onBack
    ) {
        ExampleSection(title = "底栏与选择器", surface = SectionSurface.Plain) {
            var selectedTab by remember { mutableStateOf("messages") }
            var pickerOpen by remember { mutableStateOf(false) }
            var city by remember { mutableStateOf("广州") }
            var confirmations by remember { mutableStateOf(0) }
            var dismissals by remember { mutableStateOf(0) }
            val cities = listOf("广州", "深圳")
            BottomNavBar(
                items = listOf(
                    BottomNavItem(id = "messages", label = "消息", icon = Icons.chats),
                    BottomNavItem(id = "contacts", label = "通讯录", icon = Icons.addressBook),
                ),
                selectedId = selectedTab,
                onSelect = { selectedTab = it },
                accessory = null,
                trailingAction = BottomNavAction(Icons.magnifyingGlass, "选择城市") { pickerOpen = true },
            )
            Text("当前城市：$city")
            Text("确认：$confirmations，关闭：$dismissals")
            Picker.Single(
                visible = pickerOpen,
                title = "城市选择器",
                data = cities,
                selectedIndex = cities.indexOf(city),
                onConfirm = { _, value ->
                    city = value
                    confirmations++
                    pickerOpen = false
                },
                onCancel = {
                    dismissals++
                    pickerOpen = false
                },
                onDismiss = {
                    dismissals++
                    pickerOpen = false
                },
            )
        }

        // The bar is a surface itself, so every section shows it on the page background.
        ExampleSection(
            title = "基础用法",
            description = "应用一级页面之间的切换，可带数字角标或红点",
            surface = SectionSurface.Plain
        ) {
            var selectedId by remember { mutableStateOf("messages") }

            BottomNavBar(
                items = listOf(
                    BottomNavItem(
                        id = "messages",
                        label = "消息",
                        icon = Icons.chats,
                        badgeCount = 12
                    ),
                    BottomNavItem(
                        id = "contacts",
                        label = "通讯录",
                        icon = Icons.addressBook,
                        showBadgeDot = true
                    ),
                    BottomNavItem(
                        id = "me",
                        label = "我",
                        icon = Icons.userCircle
                    )
                ),
                selectedId = selectedId,
                onSelect = { selectedId = it }
            )

            Text(
                text = "当前选中:${BASIC_LABELS[selectedId] ?: selectedId}",
                style = Theme.typography.bodySmall,
                color = colors.mutedForeground
            )
        }

        ExampleSection(
            title = "角标溢出",
            description = "一位数、两位数与超过 99 的角标，超出显示 99+ 且不被截断",
            surface = SectionSurface.Plain
        ) {
            var selectedId by remember { mutableStateOf("five") }

            BottomNavBar(
                items = listOf(
                    BottomNavItem(id = "five", label = "少量", icon = Icons.chats, badgeCount = 5),
                    BottomNavItem(id = "ninetynine", label = "临界", icon = Icons.bell, badgeCount = 99),
                    BottomNavItem(id = "overflow", label = "溢出", icon = Icons.envelopeSimple, badgeCount = 120)
                ),
                selectedId = selectedId,
                onSelect = { selectedId = it }
            )
        }

        ExampleSection(
            title = "禁用项",
            description = "禁用的标签可见但不可点击",
            surface = SectionSurface.Plain
        ) {
            var selectedId by remember { mutableStateOf("feed") }

            BottomNavBar(
                items = listOf(
                    BottomNavItem(id = "feed", label = "首页", icon = Icons.house),
                    BottomNavItem(id = "discover", label = "发现", icon = Icons.magnifyingGlass, disabled = true),
                    BottomNavItem(id = "profile", label = "我的", icon = Icons.user)
                ),
                selectedId = selectedId,
                onSelect = { selectedId = it }
            )
        }
    
        ExampleSection(
            title = "附件位与搜索按钮",
            description = "accessory：标签栏上方常驻的内容（迷你播放器、通话中）；trailingAction：末尾独立的圆形按钮",
            surface = SectionSurface.Plain
        ) {
            var selectedId by remember { mutableStateOf("messages") }
            var playing by remember { mutableStateOf(true) }
            var searches by remember { mutableStateOf(0) }
            BottomNavBar(
                items = listOf(
                    BottomNavItem(id = "messages", label = "消息", icon = Icons.chats),
                    BottomNavItem(id = "contacts", label = "通讯录", icon = Icons.addressBook),
                    BottomNavItem(id = "me", label = "我", icon = Icons.userCircle),
                ),
                selectedId = selectedId,
                onSelect = { selectedId = it },
                accessory = {
                    Row(
                        Modifier.fillMaxWidth().background(colors.muted, Theme.shapes.full)
                            .padding(start = Spacing.lg, end = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("正在播放：晴天", style = Theme.typography.bodySmall, color = colors.foreground, modifier = Modifier.weight(1f))
                        Button(onClick = { playing = !playing }, icon = if (playing) Icons.pause else Icons.play,
                            shape = ButtonShape.CIRCLE, theme = ButtonTheme.DEFAULT, type = ButtonType.TEXT,
                            contentDescription = if (playing) "暂停" else "播放")
                    }
                },
                trailingAction = BottomNavAction(Icons.magnifyingGlass, "搜索") { searches++ },
            )
            Text("搜索按钮点击：$searches 次", style = Theme.typography.bodySmall, color = colors.mutedForeground)
        }
        ExampleSection(
            title = "滚动收起",
            description = "rememberHideOnScroll(listState)：往下读时收起，往回滚或到顶部时出现",
            surface = SectionSurface.Plain
        ) {
            val listState = rememberLazyListState()
            var selectedId by remember { mutableStateOf("messages") }
            Box(Modifier.fillMaxWidth().height(Spacing.massive * 5).clip(Theme.shapes.md).background(colors.surface)) {
                GearLazyColumn(Modifier.fillMaxSize(), state = listState) {
                    items(40) { i -> Text("第 ${i + 1} 条消息", modifier = Modifier.padding(Spacing.lg)) }
                }
                BottomNavBar(
                    items = listOf(
                        BottomNavItem(id = "messages", label = "消息", icon = Icons.chats),
                        BottomNavItem(id = "me", label = "我", icon = Icons.userCircle),
                    ),
                    selectedId = selectedId,
                    onSelect = { selectedId = it },
                    modifier = Modifier.align(Alignment.BottomCenter),
                    visible = rememberHideOnScroll(listState),
                )
            }
        }
}
}
