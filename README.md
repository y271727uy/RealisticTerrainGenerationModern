# Realistic Terrain Generation Modern (RTGM)

面向 **Minecraft 1.20.1 / Forge / Java 17** 的 RTG 现代化工程。

## 项目信息

- 模组 ID / 资源命名空间：`rtgm`。
- 作者：`y271727uy`。
- 基础包 / Maven group：`rtgm.y271727uy`。
- 主类：`rtgm.y271727uy.RTGMod`。
- 版本：`0.1.0-alpha`；许可证：`GPL-3.0`。
- 目标环境：Minecraft `1.20.1`、Forge `47.1.3`、Java `17`。
- 构建产物：`build/libs/rtgm-1.20.1-0.1.0-alpha.jar`。
- Maven 坐标：`rtgm.y271727uy:rtgm-1.20.1:0.1.0-alpha`。

模组元数据、JAR 清单和 Maven 发布元数据使用 `gradle.properties` 中的项目名称、版本及作者配置。上游来源和署名见 [CREDITS.md](CREDITS.md)，该文件与许可证一同打入 JAR 的 `META-INF` 目录。

## 当前阶段

已开始正式移植 RTGC 的数值内核。当前 `rtgm:realistic` 世界使用上游噪声、大陆场、四档气候与基础群系池，按 RTGC 四级权重混合地形，并在群系交界处混合地表画笔，并接入河曲、Voronoi 河网和河床雕刻。地形通过密度函数接入原版 `NoiseBasedChunkGenerator`；洞穴、含水层、矿脉、装饰和结构沿用现代生成管线，地表接入旧版画笔，平原小麦、花卉、灌木、Robur 橡树/桦树及普通海滩棕榈、普通、山地及雪地针叶林的可变树群、倒木、灌木与苔石通过现代植被阶段生成。巨型松木针叶林增加 RTGC 树形与林下装饰，巨型云杉针叶林增加倒木。普通森林、桦木森林及老龄桦木森林已接入 RTGC 的可变树形、倒木、灌木和花卉。花林生成旧版单格花、双格花和稀疏树木；下界与末地保留原版设置。

黑森林与山地黑森林也已接入 RTGC 树形和林下装饰，普通黑森林增加巨型蘑菇与蛛网。丛林与山地丛林接入巨型丛林树、红树、棕榈及林下装饰，稀疏丛林接入倒木。

沙漠与三种恶地接入各自的地表装饰和河岸绿洲，疏林恶地额外生成旧版小橡树。

三种稀树草原接入可变金合欢树、灌木和双格草。风袭稀树草原与高原共用河岸绿洲，高原还生成仙人掌。

沼泽增加柳树、枯松和林下装饰。红树林使用现代红树材质生成 RTGC 的两种木棉树形。

北方森林过渡带按 9∶9∶2 混生云杉、秋色桦树和矮橡树。装有 Biomes O’ Plenty 时，秋色桦树使用该模组的黄秋叶，独立运行时使用原版桦树叶。

雨林过渡带混生椰子树、直干棕榈、两种灰桦树形和夏栎，林下有开花灌木。装有 Biomes O’ Plenty 时使用它的棕榈木、棕榈叶和开花橡树叶。独立运行时用丛林木、丛林叶和盛开的杜鹃树叶代替。

热带雨林过渡带生成桃花心木、两种高灰桦树形，以及使用橡木树干的桉树。桃花心木优先使用 Biomes O’ Plenty 的木材与树叶，独立运行时使用原版丛林木材与树叶。缺少桉树叶时使用原版橡树叶。

草甸过渡带稀疏生成三种树形，按 3∶1∶1 选取云杉、圆冠树和小橡树。圆冠树优先使用 Biomes O’ Plenty 的冷杉材质，独立运行时使用云杉材质。

风袭丘陵系列接入奥地利松、倒木、灌木与苔石，各档案使用独立的树木批次。

山间暗河有洞厅、天窗和洞顶藤蔓。火山地标有熔岩口、通道和黑曜石岩浆房。独立熔岩洞有地表竖井、熔岩湖和地下支洞。

普通河流和冻河按雕刻后的地形高度与河流强度划定。平缓的水下河床有沙面和砾石底层，穿过沼泽、红树林与海洋的水道保留当地群系。

地表池塘以最低岸线为液面，生成前检查池底是否封闭。沙漠、海洋和部分高原群系默认跳过地表水池。可在世界预设群系源的 `surface_water_lake_multiplier_by_biome` 和 `surface_lava_lake_multiplier_by_biome` 中按群系 ID 设置倍率，范围为 0 至 10。地表熔岩池默认关闭。

地下水池和熔岩池沿用旧版的抽样高度。池盆会避开已有水体与熔岩冲突的区域，熔岩池的底部和部分侧壁由石头包围。

积雪和结冰沿用旧版的海拔温度曲线。高地水面可以先结冰，到更冷处才会积雪。雪会落在距地面 32 格范围内能承雪的最高位置，包括树冠。

这仍是移植中的 alpha。地表大陆、气候和群系选择已切换到 RTGC 布局，原版代理提供地下洞穴群系。51 个基础地形档案由 40 个现代群系承载，火山另有独立群系。基础档案已接入方向边界、山地链和各自的地表画笔。另外加入了 1.12 之后的原版地表群系。安装 Biomes O’ Plenty 后，会再加入它现代版的全部 56 个地表群系。其他模组和数据包的主世界群系会自动接入，见“群系兼容”。从旧版 RTGM 更新后请新建世界，否则新旧区块交界处会出现断层。完整范围、已接入部分和验证方式见 [PORTING.md](PORTING.md)。

## 使用

创建**新世界**，在世界类型中选择 **真实地形生成现代版（RTGM）** / **Realistic Terrain Generation Modern**。普通世界预设保持原版地形。专用服务器可在 `server.properties` 中设置：

```properties
level-type=rtgm:realistic
```

可在数据包的世界预设中调整新区块的积雪。在主世界生成器的 `biome_source` 对象里添加 `"snow_layer_temp": 0.12`，即可让较暖的地表也产生薄雪。默认阈值为 0.08，可用范围为 0.05 至 0.15。添加 `"use_snow_layers": false` 可关闭生成末尾的薄雪铺设，低温水源仍会结冰。

同一对象接受 `"disable_rtg_decorations": true`，让新区块使用现代原版植被。只想按群系切换时可添加 `"disabled_rtg_decoration_biomes": ["minecraft:sparse_jungle"]`。名单使用承载群系 ID，并按每个区块的布局群系选择装饰。

`use_caves` 和 `use_ravines` 可分别控制主世界的原版洞穴开凿和峡谷开凿，默认均为 `true`。噪声洞穴、含水层、暗河和熔岩地标由各自的生成流程控制。

`use_dungeons` 控制刷怪笼房的生成，默认开启。`dungeon_chance` 是每个区块的尝试总次数，默认 8，支持 0 至 256。尝试次数会分给现代浅层和深层刷怪笼房。

可用 `use_villages`、`use_mineshafts`、`use_temples`、`use_monuments`、`use_mansions` 和 `use_strongholds` 分别控制新区块中的原版结构，默认全部开启。`use_temples` 包括沙漠神殿、丛林神庙、雪屋和沼泽小屋。

旧版池塘可用 `use_water_lakes` 和 `use_lava_lakes` 分别开关，默认开启。`water_lake_chance` 和 `lava_lake_chance` 的默认值分别是 10 和 80。数值越大，池塘越少。设为 0 或负数可关闭对应的池塘生成。

RTGM 树木密度使用 `tree_density_multiplier`，默认 1.0。可额外为承载群系设置倍率，例如 `"tree_density_by_biome": {"minecraft:meadow": 0.5}`。两种倍率相乘，结果最高为 5，再乘旧版的 0.4 系数。

## 群系兼容

新建世界时，RTGM 会读取当前所有主世界群系，按标签和气候放入合适的位置，并套用 RTGC 地形。群系保留自己的地表和植被，不需要逐个适配。

归类不合适时，可在数据包中添加 `data/<命名空间>/rtgm_landscapes/<群系>.json`。所有字段都可省略：

```json
{
  "enabled": true,
  "climate": "hot",
  "placement": "small",
  "terrain": "badlands"
}
```

- `climate`：`snow`、`cold`、`hot`、`wet`。
- `placement`：常用 `core`、`small`、`island`、`littoral`、`ocean`、`deep_ocean`、`coast`。
- `terrain`：`plains`、`forest`、`hills`、`plateau`、`mountains`、`peaks`、`jungle`、`swamp`、`dunes`、`badlands`、`island`、`beach`、`ocean`、`deep_ocean`。

`"enabled": false` 或 `#rtgm:exclude` 标签会排除该群系，对原版、BOP、海洋、海岸和洞穴群系同样有效。标签优先于此文件。某个气候的群系被全部排除时，由相近气候的群系填补；陆地或海洋一个不剩时，会保留一个默认群系并在日志中说明。河流、冰河和火山岛不能排除。

没有主世界标签的群系可加入 `#rtgm:include`。对已有专属地貌的群系使用此文件，会改用自动地貌。

结果保存在世界的 `data/rtgm_biomes.json`，只在新建世界时计算。之后增减模组不会移动已有群系。删除该文件可重新计算，但新旧区块交界处会出现断层。

本版本已将早期原型的 `rtg:` 命名空间统一为 `rtgm:`；旧 alpha 存档不提供自动迁移，请创建新世界。

世界生成算法目前处于 alpha 阶段；后续调整可能影响新生成区块，不承诺跨版本地形一致性。

## 编译与验证（PowerShell）

本工程使用 D 盘现有 Gradle 缓存：

```powershell
$env:GRADLE_USER_HOME = 'D:\document\dev\gradle\.gradle'
.\gradlew.bat --no-daemon compileJava
```

运行真实注册表环境中的集成测试：

```powershell
$env:GRADLE_USER_HOME = 'D:\document\dev\gradle\.gradle'
.\gradlew.bat --no-daemon runGameTestServer
```

在 Git Bash 中可用 `bash tools/run_gametests.sh` 编译一次，再用两台服务器并行运行同一批测试。需用 `RTGM_JAVA17` 或 `build/gametest-java.txt` 指定 Java 17 的路径。

测试覆盖预设编解码、原版预设隔离、种子可复现性、负坐标和区块边界附近的高度连续性、河网与河流群系对齐，海洋、河流、山地的方块列生成，以及 RTGM 世界中完成地表和装饰阶段的相邻区块。测试世界位于 `build/gametest/rtgm`，与开发客户端存档分开。另包含 1008 个地形样本、1156 组河网样本、1156 个大陆/气候/布局样本、3072 个混合区块列及 43500 组地表的独立旧源码比对，以及并行噪声、布局和区块混合测试。另有 47360 组旧灌木/装饰调用、320 组装饰分派及 3240 组旧橡树/桦树及 10752 组旧作物/单格花与 3888 组棕榈及 14400 组倒木、2880 组针叶树形、768 组巨型松木针叶林树种批次、336 行树预算状态、1296 组普通及雪地可变树选择链、2160 组森林可变树、336 组森林材质重抽、1536 组双格花散布和 29952 组苔石及灌木对照。GameTests 覆盖三种针叶林档案的装饰分派、原版树接管、小树回退和随机流适配。测试源和测试结构位于 `src/test`，不打入发布 JAR。

构建 JAR：`.\gradlew.bat --no-daemon build`。开发客户端：`.\gradlew.bat --no-daemon runClient`（均需先设置上述 `GRADLE_USER_HOME`）。

## 实现位置

- `src/main/java/rtgm/y271727uy/RTGMod.java`：模组入口与密度函数类型注册。
- `src/main/java/rtgm/y271727uy/worldgen/TerrainHeight.java`：按世界种子读取 RTGC 加权地形。
- `src/main/java/rtgm/y271727uy/worldgen/terrain/`：RTGC 标量地形与河网。
- `src/main/java/rtgm/y271727uy/worldgen/TerrainSolid.java`：逐方块的 RTGC 精确地表。
- `src/main/java/rtgm/y271727uy/worldgen/biome/`：群系基类、注册表和各群系的地形、地表与装饰。
- `src/main/java/rtgm/y271727uy/worldgen/RtgBiomeSource.java`：现代群系源与河网接入。
- `src/main/java/rtgm/y271727uy/mixin/RandomStateMixin.java`：每世界噪声种子绑定。
- `src/main/resources/data/rtgm/worldgen/`：世界预设、噪声设置和密度函数。
- `src/test/java/rtgm/y271727uy/worldgen/WorldgenTests.java`：Forge GameTests。

`noise_settings/overworld.json` 以本地 Minecraft 1.20.1 的原版噪声设置为基础，替换地形主体与群系深度输入，同时使初步地表高度估计跟随 RTGM 高度。原版资源命名空间只追加世界预设标签，不覆盖原版生成设置。

## 参考与后续

`refar` 下的 RTGC（1.12.2）作为地貌、群系及装饰算法的参考；Simply Improved Terrain（1.21.1）作为现代噪声采样与密度函数处理的参考。地形内核已开始采用 RTGC 原公式，尚未引入 SIT 的旋转采样或插值改造。

其余旧版群系和装饰、生成配置、外部模组兼容及客户端验收仍待完成。旧版缺少玉石峭壁时，寒带极端暖向边界会回退到核心群系，现代版沿用这条规则。
