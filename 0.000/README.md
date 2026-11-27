# hexbooklink（帕秋莉书页显示）

咒法学友好 + 帕秋莉手册扩展的小附属：把“这叠物品对应哪一页书”的解析同时用在一个提示框预览和一个查询跳转上。

| 操作 | 效果 |
|---|---|
| **按住 Alt** 悬停物品 | 把物品提示框**换成该物品对应的帕秋莉书页**（按提示框的样式显示整页内容） |
| **按住 Ctrl** 悬停聊天栏揭示出来的图案 | “在咒法笔记里查看”打开**图案自己的说明页**，而不是“卷轴”物品页 |
| **Ctrl + Alt** | 只出预览、不跳书（帕秋莉的充能计时器每帧被清零） |
| 书界面开着时悬停 | 不出预览（避免和书抢同一批 `BookPage` 的排版） |

## 1. Alt：把书页当提示框显示

### 触发链

- Forge 在渲染任意物品提示框前会发 `RenderTooltipEvent.GatherComponents`，事件里带着这个物品的提示框元素表；
- `PageFinder` 找出这一叠物品对应的书页：优先“物品里是图案 iota，且某本书用该图案的动作 id 作为页 anchor”，
  其次退回帕秋莉自己的“物品 → 页”映射；
- **未解锁的内容不显示**：与帕秋莉自己的 Ctrl 查询一致（`TooltipHandler` 里的 `!entry.isLocked()`），
  `PageFinder` 跳过 `entry.isLocked()` 的章节，“物品 → 页”那条还确认目标页 `BookPage#isPageUnlocked()`；
  锁着就什么也不做，提示框保持普通物品提示框；
- 找到页后清空原本的提示框元素（这一步同时把咒法学自带的图案/卷轴提示框停掉），只放一个 `PageTooltip` 元素；
- `TooltipEvents` 用 `RegisterClientTooltipComponentFactoriesEvent` 注册它的客户端渲染器 `PageTooltipComponent`，
  于是提示框里画出一整页书：纸色底、页面标题、正文、图案、组件布局全部由帕秋莉的 `BookPage` 自己画。

### 页面是怎么画出来的

- `PageView` 把 `BookEntry` 的某一页取出来，交给一个真实的 `GuiBookEntry` 当 parent，再调
  `BookPage#onDisplayed(parent, 0, 0)`——页面由此完成文字排版、组件布局（没有这一步 `PageText` 的
  `BookTextRenderer` 是 null）；
- 这个 parent 不进游戏界面：只把 `Screen` 的 `minecraft` / `font` 两个字段补上（按**类型**在 `Screen` 继承链上
  找字段，不依赖运行时字段名），`bookLeft/bookTop` 归零；
- **页面内容是页内坐标**：书本只是把 pose 平移 `(page.left, page.top)` 再渲染，所以这里直接平移到提示框的页面区
  （不要再减 `page.left/top`），左右页因此都能落在同一块区域里；
- 裁剪范围比页面区四周各大 4 像素（`BLEED`），避免个别页面在原点外侧多画一两个像素的字或阴影被切掉；
- 页面区上方额外留 14 像素（`TOP_MARGIN`）：**合成表的配方标题画在页面原点上方 6 像素**
  （`PageCrafting` 的 `recipeY - 10`，而 `recipeY = 4`），不留这段空间标题就会被切掉一半；
- 帕秋莉会把**同一批 `BookPage` 对象**交给书界面，书一打开就会用书自己的 parent/offset 重新排版；所以渲染前检查
  `page.parent`，发现被书拿走了就重新 `onDisplayed`；并且书界面开着时直接不出提示框；
- 每页准备一次就缓存（按 `BookContents` 实例分桶，每本书最多 32 页，书重新加载会换 `BookContents` 从而自然失效）。

## 2. Ctrl：图案页而不是卷轴页

聊天栏里揭示出来的图案由 `InlinePatternData` 渲染，它给的悬停事件是一个**写入了该图案的 `hexcasting:scroll_medium`**。
帕秋莉的 `TooltipHandler` 按“悬停物品”查页，所以以前永远打开 `items/scroll`。

`BookContentsMixin` 注入 `vazkii.patchouli.client.book.BookContents#getEntryForStack` 的 HEAD：
物品里是单个图案 iota 时，用 `HexPattern.fromNBT` → `PatternRegistryManifest.matchPattern(pattern, null)` 得到动作 id，
咒术笔记每个图案页的 `anchor` 就是动作 id，于是返回 (entry, 页号/2)。其余情况返回 null，帕秋莉保持原行为。

**远古卷轴（卓越法术）**：这类卷轴装的是 per-world 图案，形状每个存档现生成，客户端不一定认得；但卷轴带
`op_id`（`ItemScroll.TAG_OP_ID`，掉落函数 `AddPerWorldPatternToScrollFunc` 写入动作 id，如 `hexcasting:flight`），
`HexPatternAction` **优先读 `op_id`** 再退回形状匹配，于是远古卷轴索引到 `patterns/great_spells/*` 对应页
（14 个卓越图案页的 anchor 全部等于自身 op_id，已离线核对）。

**Alt + Ctrl 不跳书**：`TooltipChargeMixin` 在帕秋莉 `TooltipHandler#onTooltip` 的 HEAD 把它的私有静态
`lexiconLookupTime` 归零（`LookupCharge` 反射写）。计时器每帧清零，充能环填不满、书也永远不会打开。
不要把这条规则放进 `BookContents#getEntryForStack`：Alt 预览的“普通物品 → 书页”兜底也走那个方法，
按住 Alt 时让它回答 null 会让预览对非图案物品失效。

另外 `LookupHintMixin` 把帕秋莉画在提示框旁的按键徽章（默认 `Ctrl`）改成 `Ctrl | Alt`，
这样两个功能都能被看到（帕秋莉改版导致注入点变化时它只是不生效，不会崩游戏）。

## 3. 依赖

| 依赖 | 必要性 | 说明 |
|---|---|---|
| `patchouli` | 必需 | 书页对象与提示框渲染全靠它 |
| `hexcasting` | **可选** | 只在 `HexBridge` 里经 `ModList` 判断后才加载 `HexPatternAction`；没有咒法学时 Alt 功能对“有书页的普通物品”仍然有效，Ctrl 功能自动失效 |

## 4. 构建

```
python <仓库>\.tools\build_jar.py --project "J:\[我的世界]MC\hex\帕秋莉显示"
# -> J:\[我的世界]MC\hex\帕秋莉显示\build\libs\hexbooklink-0.1.0.jar
```

- 本沙盒里 `javac` 不能在工作区外创建输出目录，所以调试时先把项目拷进工作区（`.tools/hexbooklink-dev`）再构建，
  构建产物再拷出去；用户自己的终端直接在工作目录构建没问题；
- Mixin 通过 jar 的 `MixinConfigs` 清单属性注册，编译用 `.tools/deps/mixin-0.8.5.jar`。

## 5. 已知限制

- 页面按 1:1 画（116×156 GUI 像素），不缩放；纸边 8 像素、上方留 14 像素；
- 只显示一页（跨页取左页），不显示左右双页；
- 页面文案用的是书自己的本地化键，跟随游戏语言。

## 6. 自测与调试

- `-Dhexbooklink.test.always=true`：不按 Alt 也常驻预览，方便只用鼠标验证渲染；
- 注入点排查顺序：`injectors.defaultRequire` → `require` → `remap` → 目标方法名（帕秋莉版本变化时最可能在这）；
- **Mixin 注入 void 方法必须带 `CallbackInfo`**（有返回值用 `CallbackInfoReturnable<T>`）：少了它会在目标类第一次
  加载时抛 `InvalidInjectionException: Invalid descriptor` 并整局崩溃，`require = 0` 也拦不住。
