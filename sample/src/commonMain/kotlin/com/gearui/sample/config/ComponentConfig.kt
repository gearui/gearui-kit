package com.gearui.sample.config

/**
 * Component configuration - metadata for every component
 *
 */
data class ComponentInfo(
    val id: String,
    val nameZh: String,
    val nameEn: String,
    val category: ComponentCategory,
    val route: String,
    val descriptionZh: String = "",
    val descriptionEn: String = ""
)

enum class ComponentCategory {
    BASIC,
    FORM,
    NAVIGATION,
    DATA_DISPLAY,
    FEEDBACK,
    LAYOUT
}

object ComponentConfig {
    val all: List<ComponentInfo> = listOf(
        // Basic components
        ComponentInfo("button", "按钮", "Button", ComponentCategory.BASIC, "/components/button", "用于触发操作", "Trigger actions"),
        ComponentInfo("button-group", "按钮组", "ButtonGroup", ComponentCategory.BASIC, "/components/buttongroup", "相连按钮组与分体按钮", "Connected buttons and split button"),
        ComponentInfo("fab-menu", "浮动按钮菜单", "FabMenu", ComponentCategory.BASIC, "/components/fabmenu", "浮动按钮展开一组操作", "A floating button that opens actions"),
        ComponentInfo("icon", "图标", "Icon", ComponentCategory.BASIC, "/components/icon", "图标展示", "Icon display"),
        ComponentInfo("icon-render", "图标渲染验证", "Icon Render", ComponentCategory.BASIC, "/components/icon-render", "PNG/SVG 资源渲染能力验证", "PNG/SVG resource rendering"),
        ComponentInfo("link", "链接", "Link", ComponentCategory.BASIC, "/components/link", "文本链接与链接按钮", "Link and LinkButton"),
        ComponentInfo("suggestion", "推荐问题", "SuggestionChips", ComponentCategory.BASIC, "/components/suggestion", "快捷回复与推荐问题", "Quick replies and suggested questions"),
        ComponentInfo("close-button", "关闭按钮", "CloseButton", ComponentCategory.BASIC, "/components/close-button", "统一的关闭/移除按钮", "Unified dismiss button"),
        ComponentInfo("pressable-feedback", "按压反馈", "PressableFeedback", ComponentCategory.BASIC, "/components/pressable-feedback", "任意可点区域的缩放与高亮", "Scale and highlight for any tappable area"),
        ComponentInfo("text", "文本", "Text", ComponentCategory.BASIC, "/components/text", "文本展示", "Text display"),
        ComponentInfo("tag", "标签", "Tag", ComponentCategory.BASIC, "/components/tag", "标记和分类", "Marking and classification"),
        ComponentInfo("badge", "徽标", "Badge", ComponentCategory.BASIC, "/components/badge", "消息数量提示", "Message count indicator"),
        ComponentInfo("divider", "分割线", "Divider", ComponentCategory.BASIC, "/components/divider", "内容分隔", "Content separator"),

        // Form components
        ComponentInfo("input", "输入框", "Input", ComponentCategory.FORM, "/components/input", "文本输入", "Text input"),
        ComponentInfo("checkbox", "复选框", "Checkbox", ComponentCategory.FORM, "/components/checkbox", "多选操作", "Multiple selection"),
        ComponentInfo("agreement", "协议勾选", "AgreementCheckbox", ComponentCategory.FORM, "/components/agreement", "协议与隐私同意", "Terms and privacy consent"),
        ComponentInfo("radio", "单选框", "Radio", ComponentCategory.FORM, "/components/radio", "单选操作", "Single selection"),
        ComponentInfo("input-otp", "验证码输入", "InputOTP", ComponentCategory.FORM, "/components/input-otp", "分格验证码输入", "One-time code input"),
        ComponentInfo("combo-box", "输入选择器", "ComboBox", ComponentCategory.FORM, "/components/combo-box", "输入筛选的下拉选择", "Filterable suggestions"),
        ComponentInfo("number-field", "数字输入", "NumberField", ComponentCategory.FORM, "/components/number-field", "可输入可步进的数字字段", "Typed and stepped number"),
        ComponentInfo("toggle-button", "切换按钮", "ToggleButton", ComponentCategory.FORM, "/components/toggle-button", "保持按下状态的按钮与按钮组", "Toggle and button group"),
        ComponentInfo("input-group", "输入框组", "InputGroup", ComponentCategory.FORM, "/components/input-group", "带前后附加块的输入框", "Field with attached blocks"),
        ComponentInfo("switch", "开关", "Switch", ComponentCategory.FORM, "/components/switch", "开关选择", "Toggle switch"),
        ComponentInfo("slider", "滑块", "Slider", ComponentCategory.FORM, "/components/slider", "数值选择", "Value selection"),
        ComponentInfo("stepper", "步进器", "Stepper", ComponentCategory.FORM, "/components/stepper", "数字增减", "Number stepper"),
        ComponentInfo("textarea", "多行输入", "Textarea", ComponentCategory.FORM, "/components/textarea", "多行文本输入", "Multiline text input"),
        ComponentInfo("rate", "评分", "Rate", ComponentCategory.FORM, "/components/rate", "评分操作", "Rating"),
        ComponentInfo("select", "下拉选择", "Select", ComponentCategory.FORM, "/components/select", "下拉选择器", "Dropdown selector"),
        ComponentInfo("picker", "选择器", "Picker", ComponentCategory.FORM, "/components/picker", "多列选择", "Multi-column picker"),
        ComponentInfo("datepicker", "日期选择", "DatePicker", ComponentCategory.FORM, "/components/datepicker", "日期时间选择", "Date & time picker"),
        ComponentInfo("upload", "上传", "Upload", ComponentCategory.FORM, "/components/upload", "文件上传", "File upload"),
        ComponentInfo("form", "表单", "Form", ComponentCategory.FORM, "/components/form", "表单容器", "Form container"),
        ComponentInfo("cascader", "级联选择", "Cascader", ComponentCategory.FORM, "/components/cascader", "级联选择器", "Cascade selector"),
        ComponentInfo("listbox", "选项列表", "ListBox", ComponentCategory.FORM, "/components/listbox", "在页面里直接列出的单选/多选", "Single or multiple choice shown in the page"),
        ComponentInfo("questionnaire", "问卷提问", "Questionnaire", ComponentCategory.FORM, "/components/questionnaire", "逐题提问，单选/多选/自由输入，AI 澄清与向导", "Step-by-step questions: choices, free text, agent prompts"),
        ComponentInfo("typed-form", "异步表单", "TypedForm", ComponentCategory.FORM, "/components/typed-form", "类型化字段、异步校验与服务端错误", "Typed fields, async checks, server errors"),
        ComponentInfo("colorpicker", "颜色选择", "ColorPicker", ComponentCategory.FORM, "/components/colorpicker", "色板、色域平面与十六进制输入", "Swatches, color plane and hex entry"),

        // Navigation components
        ComponentInfo("navbar", "导航栏", "NavBar", ComponentCategory.NAVIGATION, "/components/navbar", "通用页面导航栏", "Page navigation bar"),
        ComponentInfo("bottom-navbar", "底部导航栏", "BottomNavBar", ComponentCategory.NAVIGATION, "/components/bottom-navbar", "应用底部主导航", "App bottom navigation"),
        ComponentInfo("tabs", "选项卡", "Tabs", ComponentCategory.NAVIGATION, "/components/tabs", "内容切换", "Content switching"),
        ComponentInfo("drawer", "抽屉", "Drawer", ComponentCategory.NAVIGATION, "/components/drawer", "侧滑抽屉", "Slide drawer"),
        ComponentInfo("steps", "步骤条", "Steps", ComponentCategory.NAVIGATION, "/components/steps", "步骤指示", "Step indicator"),
        ComponentInfo("indexbar", "索引栏", "IndexBar", ComponentCategory.NAVIGATION, "/components/indexbar", "通讯录字母索引", "Alphabet index"),
        ComponentInfo("segmented", "分段控制", "Segmented", ComponentCategory.NAVIGATION, "/components/segmented", "分段选择", "Segmented control"),
        ComponentInfo("runtime-insets", "运行时安全区调试", "Runtime Insets", ComponentCategory.NAVIGATION, "/components/runtime-insets", "运行时安全区数据快照", "Runtime safe-area snapshot"),
        ComponentInfo("navigator-kuikly-spike", "Navigator Kuikly 验证", "Navigator Spike", ComponentCategory.NAVIGATION, "/components/navigator-kuikly-spike", "Navigator Phase 0 运行时能力验证", "Navigator Phase 0 runtime spike"),
        ComponentInfo("runtime-material", "毛玻璃能力验证", "Material Probe", ComponentCategory.NAVIGATION, "/components/runtime-material", "毛玻璃与降级行为验证", "Frosted glass and degradation probe"),
        ComponentInfo("runtime-tabhost", "TabHost 保活验证", "TabHost Probe", ComponentCategory.NAVIGATION, "/components/runtime-tabhost", "保活与重建的帧率对照", "Keep-alive vs rebuild frame cost"),
        ComponentInfo("runtime-performance", "性能基准", "Performance", ComponentCategory.NAVIGATION, "/components/runtime-performance", "主题切换耗时与长列表掉帧", "Theme switch time and long-list jank"),
        ComponentInfo("navigator-v1-demo", "Navigator v1 演示", "Navigator v1 Demo", ComponentCategory.NAVIGATION, "/components/navigator-v1-demo", "Navigator v1 栈式跳转 + 边缘滑动返回", "Navigator v1 stack + edge swipe pop"),
        ComponentInfo("toolbar", "工具栏", "Toolbar", ComponentCategory.NAVIGATION, "/components/toolbar", "一组相关操作，窄屏自动换行", "Related actions that wrap on narrow screens"),

        // Data display
        ComponentInfo("list", "列表", "List", ComponentCategory.DATA_DISPLAY, "/components/list", "列表展示", "List display"),
        ComponentInfo("card", "卡片", "Card", ComponentCategory.DATA_DISPLAY, "/components/card", "卡片容器", "Card container"),
        ComponentInfo("cell", "单元格", "Cell", ComponentCategory.DATA_DISPLAY, "/components/cell", "列表单元组件", "List cell component"),
        ComponentInfo("cellgroup", "单元格组", "CellGroup", ComponentCategory.DATA_DISPLAY, "/components/cellgroup", "成组的列表行", "Grouped list rows"),
        ComponentInfo("table", "表格", "Table", ComponentCategory.DATA_DISPLAY, "/components/table", "数据表格", "Data table"),
        ComponentInfo("image", "图片", "Image", ComponentCategory.DATA_DISPLAY, "/components/image", "图片展示", "Image display"),
        ComponentInfo("imageviewer", "图片预览", "ImageViewer", ComponentCategory.DATA_DISPLAY, "/components/imageviewer", "图片预览查看", "Image preview"),
        ComponentInfo("avatar", "头像", "Avatar", ComponentCategory.DATA_DISPLAY, "/components/avatar", "用户头像", "User avatar"),
        ComponentInfo("scroll-shadow", "滚动渐隐", "ScrollShadow", ComponentCategory.DATA_DISPLAY, "/components/scroll-shadow", "滚动区域边缘渐隐", "Fades scrollable edges"),
        ComponentInfo("collapse", "折叠面板", "Collapse", ComponentCategory.DATA_DISPLAY, "/components/collapse", "内容折叠", "Content collapse"),
        ComponentInfo("progress", "进度条", "Progress", ComponentCategory.DATA_DISPLAY, "/components/progress", "进度展示", "Progress display"),
        ComponentInfo("empty", "空状态", "Empty", ComponentCategory.DATA_DISPLAY, "/components/empty", "空数据提示", "Empty state"),
        ComponentInfo("skeleton", "骨架屏", "Skeleton", ComponentCategory.DATA_DISPLAY, "/components/skeleton", "加载占位", "Loading placeholder"),
        ComponentInfo("timeline", "时间轴", "Timeline", ComponentCategory.DATA_DISPLAY, "/components/timeline", "时间线展示", "Timeline display"),
        ComponentInfo("timeline-10k", "实时列表基准", "Timeline 10K", ComponentCategory.DATA_DISPLAY, "/components/timeline-10k", "万条记录插入与高度变化", "Prepend and resize 10,000 rows"),
        ComponentInfo("timeline-control", "原始列表对照", "LazyColumn 10K", ComponentCategory.DATA_DISPLAY, "/components/timeline-control", "万条记录性能对照", "10,000 rows without Timeline"),
        ComponentInfo("calendar", "日历", "Calendar", ComponentCategory.DATA_DISPLAY, "/components/calendar", "日历展示", "Calendar display"),
        ComponentInfo("format", "本地化格式", "Format", ComponentCategory.DATA_DISPLAY, "/components/format", "万亿缩写、相对时间、农历", "Compact numbers, relative time, lunar"),
        ComponentInfo("watermark", "水印", "Watermark", ComponentCategory.DATA_DISPLAY, "/components/watermark", "页面水印", "Page watermark"),
        ComponentInfo("meter", "计量值", "Meter", ComponentCategory.DATA_DISPLAY, "/components/meter", "已知上下限的计量值", "A measurement within known bounds"),
        ComponentInfo("user", "用户摘要", "User", ComponentCategory.DATA_DISPLAY, "/components/user", "头像、名称与说明的身份摘要", "Avatar, name and description"),
        ComponentInfo("code", "代码块", "Code", ComponentCategory.DATA_DISPLAY, "/components/code", "行内代码与可复制的代码块", "Inline code and copyable snippets"),
        ComponentInfo("codeblock", "代码块", "CodeBlock", ComponentCategory.DATA_DISPLAY, "/components/codeblock", "行号、复制、diff、超长截断", "Line numbers, copy, diff, long-code cut"),
        ComponentInfo("reasoning", "思考过程", "Reasoning", ComponentCategory.DATA_DISPLAY, "/components/reasoning", "思考中展开，结束后收起", "Model reasoning that closes when done"),
        ComponentInfo("tool-call", "工具调用", "ToolCallCard", ComponentCategory.DATA_DISPLAY, "/components/toolcall", "Agent 的一次工具调用：参数与结果", "One tool call: input and output"),
        ComponentInfo("agent-trace", "执行步骤", "AgentTrace", ComponentCategory.DATA_DISPLAY, "/components/agenttrace", "Agent 执行步骤与状态", "An agent run, step by step"),
        ComponentInfo("kbd", "快捷键标记", "Kbd", ComponentCategory.DATA_DISPLAY, "/components/kbd", "Web 与外接键盘的按键提示", "Web and external-keyboard shortcut hint"),

        // Feedback components
        ComponentInfo("swipecell", "滑动单元格", "SwipeCell", ComponentCategory.FEEDBACK, "/components/swipecell", "滑动操作单元格", "Swipeable cell"),
        ComponentInfo("actionsheet", "动作面板", "ActionSheet", ComponentCategory.FEEDBACK, "/components/actionsheet", "底部动作面板", "Bottom action sheet"),
        ComponentInfo("toast", "轻提示", "Toast", ComponentCategory.FEEDBACK, "/components/toast", "消息提示", "Message toast"),
        ComponentInfo("dialog", "对话框", "Dialog", ComponentCategory.FEEDBACK, "/components/dialog", "模态对话框", "Modal dialog"),
        ComponentInfo("tooltip", "文字提示", "Tooltip", ComponentCategory.FEEDBACK, "/components/tooltip", "文字提示", "Tooltip"),
        ComponentInfo("context-menu", "上下文菜单", "ContextMenu", ComponentCategory.FEEDBACK, "/components/context-menu", "上下文菜单", "Context menu"),
        ComponentInfo("loading", "加载", "Loading", ComponentCategory.FEEDBACK, "/components/loading", "加载状态", "Loading state"),
        ComponentInfo("alert", "警示框", "Alert", ComponentCategory.FEEDBACK, "/components/alert", "页面内状态提示", "Inline status message"),
        ComponentInfo("noticebar", "公告栏", "NoticeBar", ComponentCategory.FEEDBACK, "/components/noticebar", "滚动公告栏", "Scrolling announcement"),
        ComponentInfo("notification", "通知", "Notification", ComponentCategory.FEEDBACK, "/components/notification", "全局通知", "Global notification"),
        ComponentInfo("snackbar", "消息条", "Snackbar", ComponentCategory.FEEDBACK, "/components/snackbar", "底部消息", "Bottom message"),
        ComponentInfo("popup", "弹出层", "Popup", ComponentCategory.FEEDBACK, "/components/popup", "弹出内容", "Popup content"),
        ComponentInfo("popover", "气泡", "Popover", ComponentCategory.FEEDBACK, "/components/popover", "气泡提示", "Popover tooltip"),
        ComponentInfo("result", "结果", "Result", ComponentCategory.FEEDBACK, "/components/result", "操作结果反馈", "Operation result"),
        ComponentInfo("tour", "引导", "Tour", ComponentCategory.FEEDBACK, "/components/tour", "功能引导", "Feature guide"),

        // Layout components
        ComponentInfo("grid", "栅格", "Grid", ComponentCategory.LAYOUT, "/components/grid", "栅格布局", "Grid layout"),
        ComponentInfo("swiper", "轮播", "Swiper", ComponentCategory.LAYOUT, "/components/swiper", "内容轮播", "Content carousel"),
        ComponentInfo("searchbar", "搜索栏", "SearchBar", ComponentCategory.LAYOUT, "/components/searchbar", "搜索输入", "Search input"),
        ComponentInfo("refresh", "下拉刷新", "PullRefresh", ComponentCategory.LAYOUT, "/components/refresh", "列表下拉刷新", "Pull to refresh a list"),
        ComponentInfo("loadmore", "加载更多", "LoadMore", ComponentCategory.LAYOUT, "/components/loadmore", "列表分页加载", "Load the next page of a list"),
        ComponentInfo("bottomsheet", "底部抽屉", "BottomSheet", ComponentCategory.LAYOUT, "/components/bottomsheet", "底部弹出", "Bottom sheet"),
        ComponentInfo("backtop", "回到顶部", "BackTop", ComponentCategory.LAYOUT, "/components/backtop", "返回顶部", "Back to top")
    )

    /**
     * Components in a category
     */
    fun getByCategory(category: ComponentCategory): List<ComponentInfo> = byCategory[category].orEmpty()

    private val byCategory = all.groupBy { it.category }

    /**
     * Component by ID
     */
    fun getById(id: String): ComponentInfo? {
        return all.find { it.id == id }
    }

    /**
     * Every category and how many components it holds
     */
    val categoryCounts: Map<ComponentCategory, Int> = all
        .groupBy { it.category }
        .mapValues { it.value.size }
}

/**
 * Localised component name for a language code
 */
fun ComponentInfo.localizedName(isEnglish: Boolean): String {
    return if (isEnglish) nameEn else nameZh
}

/**
 * Localised component description for a language code
 */
fun ComponentInfo.localizedDescription(isEnglish: Boolean): String {
    return if (isEnglish) descriptionEn else descriptionZh
}
