# GearUI Kit 2.0 component names

Use the domain name for public UI components. Keep framework identity in the
package. The changes below break source and binary compatibility in 2.0.
Rebuild downstream modules together. The 1.1 branch keeps its original API.

| Package | Previous | 2.0 |
| --- | --- | --- |
| com.gearui.components.image | GearImage | Image |
| com.gearui.foundation.primitives | GearLazyColumn | LazyColumn |
| com.gearui.foundation.primitives | GearLazyRow | LazyRow |
| com.gearui.runtime | GearWindow | Window |
| com.gearui.runtime | GearRuntime | WindowRuntime |
| com.gearui.runtime | LocalGearRuntime | LocalWindowRuntime |

Use explicit imports. When implementing a wrapper that needs both layers,
alias the underlying primitive. A native list import can silently bypass
keyboard avoidance and overlay dismissal even if the call still compiles.

```kotlin
import com.gearui.components.image.Image
import com.gearui.foundation.primitives.LazyColumn
import com.tencent.kuikly.compose.foundation.Image as KuiklyImage
```

Keep the noun in icons like GearFine and GearSix. Preserve registered host
view names such as GearShadowV1 across the native bridge. Neither is a
component branding prefix. The separate Rust GearImage project is unaffected.

Run `./gradlew :gearui-kit:apiDump`, review both ABI changes, then run
`./gradlew :gearui-kit:apiCheck` and `python3 scripts/ci/check_component_names.py`.
Regenerate the sample index and skill references after public API changes.
