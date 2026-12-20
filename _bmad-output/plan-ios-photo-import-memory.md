---
title: 'iOS 拍照导入避免全尺寸解码把内存推到 jetsam'
type: bugfix
ticket: ''
created: '2026-12-20'
status: built
baseline_revision: '5a5574240f97e87bfc81b25b33271b2fe2a58b00'
route: full
route_source: auto
risk: medium
review: quick
review_source: pinned
lenses_ran: [quick]
review_loop_iteration: 0
context:
  - _bmad-output/arch-spine-social-currency/arch-spine-social-currency.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** iPhone XR 上 iOS 0.1.77 拍照导入会黑屏闪退。设备日志是 jetsam 杀前台进程（约 966–988 MB），主线程卡住约 3 秒，ImageIO HDR Metal 解码持续到被杀；测试服未收到上传。

**Approach:** 保持 `.photo` 拍摄分辨率。质量检查与压缩改为 ImageIO 按上限像素解码，预览和缩略图只持有缩小后的图，解码与压缩离开主线程。成功信号：单张 12MP/HDR 照片处理后，进程不再为全尺寸位图和主线程长任务把内存推近 1 GB。

## Boundaries & Constraints

**Always:**
- 保持拍照、相册、文件选图、清晰度检查、压缩到长边约 1600 且不超过 1 MB、最多 5 张。
- 拍摄会话继续用 `.photo`，不为省内存先降拍摄分辨率。
- 质量检查解码长边上限与 Android 一致，取 2048；界面预览长边上限与 Android `decodePreview` 一致，取 1400。
- 只改 iOS 拍照导入相关代码和必要测试。共享压缩器被注册拍照路径调用时，允许该路径自动受益。

**Never:**
- 不改 Android / 鸿蒙，不合 main，不部署，不打包，不做真机或模拟器界面自测。
- 不找回或覆盖仓库外未推送的本地 iOS 修复。
- 不改上传契约、AI 聊天页、清晰度阈值默认值 40。

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| C1 | 拍照一张 | 后置相机 `.photo` 出图 | 清晰度检查后得到长边约 1600、≤1 MB 的 JPEG；预览/缩略图不是全尺寸位图；主线程不跑完整解码压缩 | 空数据忽略 |
| C2 | 相册或文件选图 | 原图 Data，可能是 HEIC/HDR | 同一套缩小解码与压缩；界面只留缩小图 | 非图片走原文件通道 |
| C3 | 模糊图 | 拉普拉斯方差低于阈值 | 不加入 shots，提示模糊 | 与现网同一 toast |
| C4 | 已有 5 张 | shots.count == 5 | 不能再拍或再选 | 快门和加号隐藏/忽略 |
| C5 | 空或坏数据 | 空 Data / 无法解码 | 拒绝 | empty / decodeFailed |

</frozen-after-approval>

## Code Map

- `apps/ios/Qlutch/Media/PhotoQualityCompressor.swift` -- `compressOrReject` 用 `UIImage(data:)` 全尺寸解码；`fallbackVariance` 按 `cg.width * cg.height * 4` 分配整图 RGBA；`scale` 用 `UIGraphicsImageRenderer` 反复从原 `UIImage` 绘制；`retryIfUnclear` 再解一次压缩图并对原图再跑拉普拉斯。无 ImageIO 缩略解码。
- `apps/ios/Qlutch/Home/ImportSheet.swift` -- `accept` 在 MainActor 调用压缩；成功后再 `UIImage(data: bytes)`；`preview` 与 `ImportShot.image` 持有该图。相册 `PickedImage` 拉完整 `Data`。文件选择在回调里 `Data(contentsOf:)`。`takePhoto` 在主线程 `accept`。
- `apps/ios/Qlutch/Home/ImportCamera.swift` -- `sessionPreset = .photo`；`fileDataRepresentation()` 后立刻 `DispatchQueue.main.async`。保持 preset。
- `apps/ios/Qlutch/Flow/FlowView.swift` -- `acceptPackPhoto` 共用压缩器；本次不改该文件，压缩器改完后质量检查不再全尺寸解码。
- Android 对照：`PhotoQualityCompressor.decode` 长边 >2048 则 `inSampleSize`；`ImportSheet.decodePreview` 边长 >1400 则采样；相机 JPEG 后在后台线程做预览解码。
- 测试：iOS 仅有 `apps/ios/Tests/FacetedProgressRingChecks.swift` 这种独立 Swift 检查，无 XCTest target。Android 单测会读 iOS `ImportSheet.swift` 文本，改 sheet 时不要拆掉它依赖的符号字符串。

## Tasks & Acceptance

**Execution:**
- [x] `apps/ios/Qlutch/Media/PhotoQualityCompressor.swift` -- 用 ImageIO 按 2048 上限解码并应用方向；拉普拉斯只栅格化该工作图；压缩与清晰度重试都基于工作图；新增按 1400 生成展示图 -- 去掉全尺寸解码和整图 RGBA
- [x] `apps/ios/Qlutch/Home/ImportSheet.swift` -- 拍照/相册/文件的图片处理放到后台队列；`accept` 只接收已压缩字节和展示图；预览与缩略图使用展示图 -- 主线程不再解码压缩
- [x] `apps/ios/Qlutch/Home/ImportCamera.swift` -- 出图回调不要先切回主线程再处理 -- 与 sheet 后台处理衔接
- [x] `apps/ios/Tests/PhotoQualityCompressorChecks.swift` -- 独立检查：空数据、最多 5 张、1 MB 上限、源码不再对原图 `UIImage(data:)`、含 2048/1400 上限 -- 无模拟器时仍能锁住行为

**Acceptance Criteria:**
- C1: WHEN 用户在拍照导入页按下快门，THE SYSTEM SHALL 在后台完成缩小解码、清晰度检查和压缩，AND SHALL 让预览与缩略图持有长边不超过 1400 的图。
- C2: WHEN 用户从相册或文件选入图片，THE SYSTEM SHALL 走同一套缩小解码与压缩。
- C3: WHEN 清晰度检查判定模糊，THE SYSTEM SHALL 拒绝该图并提示，AND SHALL NOT 把它加入 shots。
- C4: WHEN 已有 5 张照片，THE SYSTEM SHALL 阻止继续添加。
- C5: WHEN 拍摄，THE SYSTEM SHALL 继续使用 `.photo` 会话预设。

## Implementation Notes

- 2026-12-20: ImageIO 缩略解码上限 2048/1400；ImportSheet 在 `Task.detached` 里做清晰度检查和压缩。文件选择仍在 picker 回调里读完字节，避免 security-scoped URL 在回调返回后失效。拍摄 preset 保持 `.photo`。
- Linux 环境可 `swiftc -parse`，无 ImageIO/UIKit，独立 Swift 检查未能链接运行。源码锁检查已跑过。

## Plan Change Log

## Review Triage Log

- quick / PDF classified as image: high, patch. `isImageData` now uses JPEG/PNG/GIF/WEBP/BMP/HEIF magic bytes so PDF stays on the file channel.
- quick / Swift 6 capture callback isolation: high, patch. Capture bytes are still read on the photo queue; the MainActor handler is entered on the main queue, then `processIncoming` detaches decode and compress.

## Design Notes

Android 已在质量检查前把长边收到 2048，预览收到 1400，上传仍压到约 1600。iOS 对齐这两档，拍摄分辨率不动。教材文字识别吃的是压缩后上传图，不是界面预览图。

ImageIO 缩略图：

```swift
kCGImageSourceCreateThumbnailFromImageAlways: true
kCGImageSourceCreateThumbnailWithTransform: true
kCGImageSourceThumbnailMaxPixelSize: 2048
```

`UIImage(data:)` 会按原图像素展开，4032×3024 的 RGBA 约 49 MB，HDR 更高；日志里的 ImageIO HDR Metal 解码与这条路径吻合。预览猜测里「界面继续持有完整原图」只部分成立：成功后持有的是压缩后再 `UIImage(data:)` 的图，但压缩前已经在主线程全尺寸解码，拉普拉斯还要再铺一张整图缓冲。

## Verification

**Commands:**
- `swiftc -parse apps/ios/Qlutch/Media/PhotoQualityCompressor.swift apps/ios/Qlutch/Home/ImportSheet.swift apps/ios/Qlutch/Home/ImportCamera.swift` -- 若本机无 Swift/iOS SDK，记录无法编译
- 若有 `swiftc` 且能链 UIKit：编译并运行 `apps/ios/Tests/PhotoQualityCompressorChecks.swift` 与压缩器源文件

**Manual checks (if no CLI):**
- 源码确认 `sessionPreset = .photo` 仍在；`compressOrReject` 不再 `UIImage(data: original)`；ImportSheet 图片处理不在 MainActor 上跑 `compressOrReject`。
