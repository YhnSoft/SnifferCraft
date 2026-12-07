# SnifferCraft · 嗅探工艺

SnifferCraft 是一个面向 Minecraft **1.20.1** 的 Forge 模组。它为嗅探兽加入可遗传的属性和不同类型的奶，并提供孵化器、奶液分离机和炼金台。

## 安装

1. 准备 Minecraft **1.20.1**、Forge **47.x** 和 Java **17**。项目使用 Forge **47.4.28** 开发。
2. 把 `sniffercraft-1.0.1.jar` 放入实例的 `mods` 目录。多人游戏中，服务端和客户端都需要安装同版本。
3. 进入创造模式后，翻到原版标签之后找到「嗅探工艺」，其中有机器、奶桶、火把花沙拉和催化剂。

[Jade](https://modrinth.com/mod/jade) 和 [Mekanism](https://modrinth.com/mod/mekanism) 均为可选联动。Jade 可显示嗅探兽和嗅探兽蛋的属性，以及孵化器的状态。Mekanism 的电缆和流体管道可连接相应机器，储罐的流体悬停提示会显示具体的化合物名称。

## 嗅探兽祭坛

祭坛遗迹会在新生成的沙漠出现，可用 `/locate structure sniffercraft:sniffer_altar` 查找。安装 SnifferBoss 后，手持产量、生产速度、成长速度均为 **100** 的嗅探兽蛋，右键祭坛顶部即可召唤嗅探兽首领。生存模式在首领成功出现后消耗一枚蛋，创造模式保留蛋。

## 嗅探兽与繁殖

暖水海底废墟考古获得的嗅探兽蛋，三项数值各自随机为 **1～3**，奶液产物从白、黑、红、黄、绿、蓝六种基础染料中随机产生。普通嗅探兽蛋的默认数值为 **1 / 1 / 1**，产物为普通嗅探兽奶。属性会随蛋的放置和孵化传递，物品栏中悬停在蛋上即可查看。

| 属性 | 作用 |
| --- | --- |
| 产量 | 按产蛋亲本计算，基础 **1 颗**，每满 **10** 点多产 **1 颗**。100 点时一次产 **11 颗**。 |
| 生产速度 | 缩短嗅探兽挖掘后的冷却。 |
| 成长速度 | 缩短幼年期和繁殖冷却。100 点时两者均为 **100 刻**，正常刻速下为 **5 秒**。 |

三项数值默认限制在 **1～100**。子代每项数值以向上取整的亲本均值为基准。用火把花和碗合成**火把花沙拉**，再右键喂给嗅探兽，可为下一次成功繁殖加成。与火把花种子一样，沙拉会让冷却结束的成年嗅探兽进入繁殖状态。产普通奶、染料奶和材料奶的嗅探兽都能吃沙拉。

| 吃过沙拉的亲本 | 默认属性加成 | `[traits]` 配置项 |
| --- | --- | --- |
| 0 只 | 每项独立随机 **−3～+5** | `breedingMinShift`、`breedingMaxShift` |
| 1 只 | 每项独立随机 **0～+5** | `oneSaladMinShift`、`oneSaladMaxShift` |
| 2 只 | 每项固定 **+6** | `twoSaladsShift` |

沙拉加成只作用于下一窝蛋。目前沙拉使用蘑菇煲作为临时图标。材料型嗅探兽之间杂交时，子代随机继承一方的材料产物；材料型与染料型杂交时，子代继承染料产物。两只染料型嗅探兽可以按染料混合配方繁殖出新的颜色。

## 奶液与催化剂

- 用空桶右键成年嗅探兽，可获得它当前产出的奶。普通嗅探兽奶可以饮用，提供 **6 秒生命恢复**和 **10 秒抗性提升**。
- 染料奶以颜色命名，例如「红色嗅探化合物」。材料奶按 [AllTheOres 2.2.4（Minecraft 1.20.1）](https://github.com/AllTheMods/AllTheOres/tree/92ac7ddc9ce2334ced232df2398c3af95f633b2e) 的固定清单生成。
- 玩家不能喝材料奶。用材料奶右键喂嗅探兽，每次有 **5%** 概率让它改为产出对应的材料奶。连续失败 **5 次**后，该嗅探兽会拒绝材料奶。
- 创造标签页提供随机突变催化剂和各类型的定向突变催化剂。定向突变催化剂可指定嗅探兽的奶液产物。
- 嗅探兽奶桶和流体均加入 `forge:milk` 标签。使用该标签匹配奶的模组可以识别它们。

材料奶的清单有 **27 种**，每种奶对应一种可分离出的成品材料：

| 分类 | 材料 |
| --- | --- |
| AllTheOres 金属 | 铝、铱、铅、镍、锇、铂、银、锡、铀、锌 |
| AllTheOres 合金 | 黄铜、青铜、康铜、琥珀金、末影、殷钢、流明、信素、钢 |
| AllTheOres 宝石 | 橄榄石、红宝石、蓝宝石 |
| AllTheOres 有加工支持的原版材料 | 铜、铁、金、钻石、下界合金 |

材料奶的图标已预生成。颜色取各锭或宝石贴图中占比最高的两个可见颜色，并绘制在 SnifferCraft 自己的奶液图案上。同装 AllTheOres 时优先使用其注册的材料，缺失时可采用其他模组通过 Forge 标签提供的同类成品。整合包没有对应成品时，该材料的属性和炼金配方停用，创造栏与随机催化剂也会跳过该类型。旧存档里的对应奶液按普通嗅探兽奶读取，旧定向催化剂会标为停用。

## 玩法配置

首次启动游戏或专用服务器时，SnifferCraft 会在实例目录下生成 `config/sniffercraft-materials.toml`。同一实例的所有存档共用这份文件。关闭游戏或服务器后修改，再重启。联机时客户端临时使用服务端的规则，本地文件保留。整合包可直接附带这份全局配置。

从旧版升级时，如果要沿用已有设置，请选定一个存档的 `serverconfig/sniffercraft-materials.toml`，将它复制到实例的 `config/` 目录。缺少的选项会补上默认值。

TOML 无法解析时会恢复整份默认配置。选项类型、范围或配方格式有误时会恢复对应选项的默认值，其余有效设置会保留。修复前会在同一目录备份原文件，文件名形如 `sniffercraft-materials.toml.invalid-*.bak`。读写文件失败时，游戏使用内存中的可用设置继续启动。日志会记录具体错误，单人存档房主和服务器管理员进入时也会收到提示。

工作台配方在加载数据时还会检查配方 ID、物品和序列化器。加载失败的内置配方会回退到同 ID 的默认配方。新增配方加载失败时会在日志中指出该 ID。

[完整默认配置](config-examples/sniffercraft-materials.toml)列出了所有选项。本文其他章节描述默认玩法。

| 配置段 | 可调整内容 |
| --- | --- |
| `materialMilk` | 启用自带材料、添加或禁用指定材料、管理每种产物的来源和杂交配方 |
| `traits` | 属性范围、初始属性、遗传浮动、产蛋数、挖掘冷却、幼年期、繁殖冷却和沙拉效果 |
| `milk` | 染料名单、挤奶、催化剂、喂奶成功率和次数、各类奶的可饮用状态与饮用效果 |
| `incubator` | 孵化加速开关、储电、充电、加速倍率、耗电和加速卡 |
| `separator` | 分离开关、容量、耗电、耗时、每次进料和产出 |
| `alchemy` | 触发方式、容量、每次用量、催化剂消耗、试错反馈、种子配方和固定配方 |
| `crafting` | 工作台配方的材料、排列、类别和产物 |

### 自定义材料奶

```toml
[materialMilk]
enableBuiltInMaterials = true
disabledBuiltInMaterials = ["alltheores:ruby", "minecraft:diamond"]
customMaterials = ["minecraft:amethyst_shard", "minecraft:echo_shard"]
```

- `enableBuiltInMaterials` 设为 `false` 可关闭全部自带材料类型。
- `disabledBuiltInMaterials` 按成品的标准 ID 单独关闭自带类型。
- `customMaterials` 填实际的物品 ID。有效条目会加入材料奶、定向和随机催化剂的产物池，并可作为炼金台的目标和奶液分离机的产物。填入的物品会直接用作炼金催化材料。

主动写入 `customMaterials` 的类型可以单独启用，即使自带清单已关闭。未安装的物品 ID 会被跳过。自定义奶桶从当前材质包的物品贴图动态取两种主要颜色。要禁用某种染料奶，可以把染料的物品 ID 填入 `milk.disabledDyeProducts`。

### 为每种产物配置获取方式

在 `materialMilk.acquisition` 中为已启用的产物填写规则，`item` 使用材料或染料的完整 ID。以下示例允许通过炼金和两组亲本配方获得钻石奶。紫水晶碎片作为自定义材料加入，产该奶的嗅探兽可从考古蛋获得。

```toml
[materialMilk]
customMaterials = ["minecraft:amethyst_shard"]
acquisition = [
  { item = "minecraft:diamond", archaeology = false, alchemy = true, breeding = true, hybridRecipes = ["minecraft:red_dye,minecraft:blue_dye", "minecraft:green_dye,minecraft:white_dye"] },
  { item = "minecraft:amethyst_shard", archaeology = true, alchemy = false, breeding = false }
]

[alchemy]
fixedRecipes = ["minecraft:diamond=minecraft:red_dye,minecraft:blue_dye,minecraft:green_dye,minecraft:white_dye"]
```

- `archaeology` 为 `true` 时把产物加入考古蛋的随机池，为 `false` 时移除。未填时沿用 `traits.baseEggProducts`。
- `alchemy` 为 `false` 时停用该产物的固定和种子配方。已经获得的奶仍可作为其他配方的输入。
- `breeding` 为 `false` 时，子代无法通过杂交获得该产物。为 `true` 且填写 `hybridRecipes` 时，子代只有亲本命中配方才会获得该产物。配方每条填写两个亲本产物 ID，顺序不限。若多种产物匹配同一对亲本，会从中随机选择。
- 未填 `alchemy` 或 `breeding` 时默认开启。省略 `hybridRecipes` 或填空列表，会沿用默认遗传规则。全局考古、属性和炼金开关仍生效。
- 自带材料用标准 ID，自定义材料用 `customMaterials` 中配置的 ID。亲本配方可用 `sniffercraft:sniffer_milk` 表示普通奶。

### 配置炼金和饮用

```toml
[milk]
strangeMilkEffects = ["minecraft:wither,200,0"]
```

- 炼金配方的四份输入依次对应北、东、南、西，可重复，也可填写已启用的材料奶 ID 或普通奶 ID。查找顺序为 `fixedRecipes`、`dyeRecipes`、种子配方。仅保留固定配方时，可同时关闭 `enableSeededRecipes` 和 `enableSameDyeRecipes`。
- `seededTargets` 指定可生成种子配方的目标，默认的 `@materials` 表示已启用的非染料材料。填写 `seededInputs` 可覆盖 `seededPalette` 的默认原料顺序。更改原料或 `seedSalt` 会改变种子配方。
- 饮用效果按 `效果ID,持续刻数,等级偏移` 填写，等级偏移 `0` 代表 I 级。空列表表示喝下后不附加效果。
- 机器的单次用量须配合储量设置。例如，分离机的 `inputMb` 和 `outputMb` 应小于或等于 `tankCapacity`，`powerPerTick` 应小于或等于 `energyCapacity`。原版桶的容量为 1,000 mB。

### 编辑默认配方

默认配方随游戏写入全局 TOML。要删除某个类别的默认配方，可以清空相应的列表 `[]`。工作台每行沿用 Minecraft 配方 JSON 的字段，并添加 `id`。例如给火把花沙拉的配方增加甜菜根：

```toml
[crafting]
recipes = [
  { id = "sniffercraft:torchflower_salad", type = "minecraft:crafting_shapeless", ingredients = [{ item = "minecraft:torchflower" }, { item = "minecraft:bowl" }, { item = "minecraft:beetroot" }], result = { item = "sniffercraft:torchflower_salad" } }
]
```

这个示例列表只保留沙拉。若要保留其他工作台配方，在完整列表中修改沙拉那一行。数据包可以用相同 ID 覆盖工作台配方。物品标签可通过数据包维护。

- `traits.dyeMixRecipes` 按两种亲本产物定义子代产物，优先级低于材料专属的 `hybridRecipes`。无匹配时使用 `dyeMixFallback`。若要让未列出的组合查询游戏里的染料合成配方，可开启 `useCraftingDyeRecipes`。
- `traits.hybridFallbacks` 为其他亲本组合选择结果，类别用 `plain`、`dye` 或 `material`。结果可写 `pool`、`inherit`、`prefer_dye` 或具体产物 ID。
- `separator.recipes` 用 `input` 匹配具体化合物 ID，`@compounds` 匹配其余化合物。`solid = "@material"` 表示对应成品，`fluid` 填产物奶 ID。填 `"none"` 可省去对应产出。单条配方可覆盖 `count`、`inputMb`、`outputMb`、`powerPerTick` 和 `processTicks`，也可用 `enabled = false` 禁用某种输入。

## 机器

### 嗅探兽蛋孵化器

把嗅探兽蛋放在孵化器正上方，并通过 Forge Energy（FE）供电。孵化器可储存 **32,000 FE**，最多安装 **3 张 2x 加速卡**。每张卡使速度翻倍、每刻耗电量变为四倍。电力不足时，蛋仍会按原版计时孵化。

| 加速卡 | 持续供电时的孵化速度 | 加速时耗电 |
| --- | ---: | ---: |
| 0 张 | ×4 | 16 FE/t |
| 1 张 | ×8 | 64 FE/t |
| 2 张 | ×16 | 256 FE/t |
| 3 张 | ×32 | 1,024 FE/t |

### 奶液分离机

1. 通过左侧桶槽或流体管道送入嗅探化合物。左侧下槽退还空桶，输入罐一次只接收同一种材料的化合物。
2. 接入 FE 电源。分离 **1 桶**需要 **100 刻**，耗电 **1,600 FE**。缺电或产出堵塞时会保留进度，条件恢复后继续。
3. 从中央槽取出对应的染料或材料。从右侧接取普通嗅探兽奶，也可以用管道抽出。

输入罐和输出罐各为 **8,000 mB**，储能上限为 **32,000 FE**。界面中央上方显示电量和进度，悬停在左侧液槽可查看材料和容量。

### 炼金台

1. 将染料奶送入北、东、南、西四个输入罐。四面各连一个罐，也可在界面上放入染料奶桶，下槽会退还空桶。
2. 在「合成」按钮旁放入目标奶能分离出的材料作为催化剂。例如，投入钻石指定钻石奶。染料目标用四槽同色的配方。其他目标的配方由**世界种子和目标产物**决定，同一种子下可重复推导。槽位顺序有区别，颜色可以重复。
3. 四罐各有至少 **1,000 mB** 时，点击「合成」或给炼金台一次红石脉冲。每次各消耗一桶输入并产出一桶。把空桶放进右侧上槽，从右侧下槽取出装满的奶桶，也可从底面用管道抽出。

猜对配方会保留催化剂。猜错时会消耗一个催化剂，并产出「奇怪的嗅探兽奶」。喝下后获得 **10 秒凋零 I**。悬停在产物桶或炼金台的输出液槽上可查看三个计数：

| 计数 | 含义 |
| --- | --- |
| 红 | 剩余配方中没有可匹配的这份颜色。 |
| 绿 | 颜色匹配，槽位错误。 |
| 蓝 | 颜色和槽位都正确。 |

系统先统计蓝色，再用剩余颜色统计绿色，所以重复颜色按配方所需的份数计算。四个输入罐和输出罐各为 **8,000 mB**。

## 生存合成配方

下表每一行包含三个槽位，从左往右放置。

| 物品 | 上排 | 中排 | 下排 |
| --- | --- | --- | --- |
| 嗅探兽蛋孵化器 | 铁锭 · 红石 · 铁锭 | 铜锭 · 活塞 · 铜锭 | 铁锭 · 红石 · 铁锭 |
| 2x 加速卡 | 红石 · 红石 · 红石 | 红石 · 金锭 · 红石 | 红石 · 红石 · 红石 |
| 奶液分离机 | 铁锭 · 漏斗 · 铁锭 | 铁锭 · 玻璃 · 铁锭 | 铁锭 · 铁锭 · 铁锭 |
| 炼金台 | 玻璃 · 红石 · 玻璃 | 金锭 · 炼药锅 · 金锭 | 金锭 · 金锭 · 金锭 |

火把花沙拉是无序配方，需要 **1 朵火把花 + 1 个碗**。

## 调试命令

管理员可在游戏中使用以下命令。三个参数依次为产量、生产速度、成长速度，应用时会限制在存档配置的范围内，默认为 **1～100**。

```text
/sniffercraft egg 30 20 10
/sniffercraft sniffer 100 100 100
```

`egg` 将蛋发给执行命令的玩家，`sniffer` 在玩家附近生成嗅探兽。

## 从源码构建

建议使用 **JDK 17**。项目自带 Gradle Wrapper，以 ForgeGradle 和 Parchment 映射构建。首次构建需要下载开发依赖。

Windows PowerShell：

```powershell
.\gradlew.bat build
.\gradlew.bat runClient
```

Linux 或 macOS：

```bash
./gradlew build
./gradlew runClient
```

`build` 生成可安装的 `build/libs/sniffercraft-1.0.1.jar`。在开发实例中使用 Mekanism 时，可将项目配置的 `mekanism-1.20.1-10.4.16.80.jar` 放入 `libs/`。

## 许可证

SnifferCraft 使用 [MIT 许可证](LICENCE)。[LICENSE.txt](LICENSE.txt) 记录 Minecraft Forge 和 Forge Mod Loader 的上游许可。
