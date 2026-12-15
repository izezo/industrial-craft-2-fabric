![Industrial Craft 2 — Unofficial Fabric 1.20.1 Port](docs/banner.png)

<p align="center">
  <a href="https://github.com/izezo/industrial-craft-2-fabric/releases/latest">
    <img src="https://img.shields.io/github/v/release/izezo/industrial-craft-2-fabric?style=for-the-badge&label=Latest%20Release&color=2EA043" alt="Latest Release" />
  </a>
  <a href="https://github.com/izezo/industrial-craft-2-fabric/releases/latest">
    <img src="https://img.shields.io/github/downloads/izezo/industrial-craft-2-fabric/total?style=for-the-badge&color=1F6FEB" alt="Downloads" />
  </a>
  <img src="https://img.shields.io/badge/Minecraft-1.20.1-3C8527?style=for-the-badge" alt="Minecraft 1.20.1" />
  <img src="https://img.shields.io/badge/Loader-Fabric-DBD0B4?style=for-the-badge" alt="Fabric" />
  <a href="https://boosty.to/ic2port">
    <img src="https://img.shields.io/badge/Support_on-Boosty-F15F2C?style=for-the-badge&logo=boosty&logoColor=white" alt="Support on Boosty" />
  </a>
</p>

# Industrial Craft 2 — Fabric 1.20.1 Port (`ic2port`)

[English](#english) | [Русский](#русский) | [Boosty](https://boosty.to/ic2port)

---

## English

A faithful port of **IndustrialCraft 2 Experimental (`2.8.222-ex112`, Minecraft 1.12.2)** to **Minecraft 1.20.1 (Fabric)**, modernized for 1.20.1 gameplay (vanilla Copper integration, Raw Ores with Fortune & 1.20.1-style textures, custom Advancements tab, and a visual in-game Engineer's Manual).

> [!NOTE]
> **Beta Status (`v0.1.0-beta`):** This port is still in active development. Bugs, edge cases, and minor discrepancies in mechanics, recipes, or balance compared to the original IndustrialCraft 2 Experimental (1.12.2) may still occur — especially in multiplayer, long survival sessions, or alongside other mods. If you spot an issue, please open an Issue in this repository.

### Key Features

- **EU Energy Network (E-Net):** LV/MV/HV/EV/IV tiers (32 → 8192 EU/t), Kirchhoff conductance solver with wire losses, directional transformers (step-down / redstone step-up), detector & splitter cables, BatBox / CESU / MFE / MFSU / Chargepads with redstone modes, and Wattmeter (EU Reader) diagnostics.
- **Classic IC2 Hazards (`config/ic2port.ini`):** Overvoltage cable melting & machine explosions, bare-wire electrocution, uranium/plutonium/MOX radiation (mitigated by Hazmat Suit, Quantum Armor, Containment Box, and Anti-Radiation Pills), reactor meltdowns, and dry-boiler steam explosions.
- **Heat (hU), Kinetic (kU), Steam & 23 Generators:** Coal, Geothermal, Semifluid, Solar, Wind, Water, RTG, Solid/Fluid/Electric/RT Heat Generators, Stirling, Wind/Water/Steam Kinetic Generators, Copper Boiler, Steam Generator, and Repressurizer.
- **Ores & Processing (1.20.1 Modernized):**
  - Uses vanilla Copper alongside IC2 Tin, Lead, Silver, and Uranium (Stone + Deepslate veins with reworked 1.20.1-style mineral textures).
  - Mining without Silk Touch drops **Raw Ores** (Fortune supported) with compact **Raw Ore Blocks**, while keeping classic **2× Macerator doubling** into Crushed Ore → Ore Washer → Thermal Centrifuge.
- **Machines, Multiblocks & Logistics:** Iron / Electric / Induction Furnaces, Macerator, Compressor, Extractor, Metal Former (Rolling / Extruding / Cutting), Blast Furnace, 3×3×3 Coke Kiln multiblock, Block Cutter, Recycler & Scrap Boxes, Canner / Bottling Plant, Fermenter, Industrial Workbench, Turning Table, Miners, Pump, Fluid Pipes & Regulators, Sorting Machine, Batch Crafter, Teleporter, Tesla Coil, Chunk Loader, Personal Safe, Trade-O-Mat, and Energy-O-Mat.
- **Nuclear Reactors & Explosives:** 6×3–6×9 EU reactors with Reactor Chambers, 5×5×5 Fluid Reactors, 2-phase heat distribution, MOX heat scaling, condensator auto-injectors, plus Industrial TNT (ITNT), Dynamite, Sticky Dynamite, and configurable Nuclear Bomb (Nuke).
- **Liquid UU-Matter Pipeline:** Mass Fabricator (with Scrap / Scrap Box amplifiers) → Scanner → Crystal Memory / Pattern Storage → Replicator & UU Assembly Bench.
- **Tools, Armor & Transport:** Mining / Diamond / Iridium Drills (3×3 / Fortune III / Silk Touch), Chainsaw, Mining Laser, Nano Saber, Classic & Electric Wrenches, Treetap, CF Sprayer, OD/OV Scanners, BatPacks/Lappacks, Jetpacks (Hover Mode), Nano & Quantum Armor with mode keybinds (`M`, `Alt+M`, `Shift+Alt+M`, `B+Alt+M`), and Rubber / Carbon / Electric Boats.
- **Agriculture & Brewing:** 32 cross-breedable crops (tiers 1–13), Crop Sticks, Cropnalyzer, Weeding Trowel, Weed-EX, Cropmatron, Crop Harvester, Booze Barrel (7 brews), and Coffee.
- **In-Game Guide Book & Advancements:**
  - **IC2 Engineer's Manual (`ic2port:guide_book`):** Granted on first join (or crafted from Book + Copper Ingot) — 12 chapters / 36 illustrated pages with search, 3×3 crafting grids, processing flowcharts, spec tables, Mark-I reactor layout, and 3×3×3 multiblock layers.
  - **37 IC2 Advancements** on a dedicated advancement tab.
- **Mod Integrations & Localization:** Native **JEI**, **REI 12**, and **Jade 11** plugins, authentic IC2 sounds & 3D renderers, and complete **English + Russian** localization.

### Version Roadmap

- **Multi-Version Adaptation:** Following this `1.20.1 (Fabric)` beta, adaptation is planned for **all Minecraft versions starting from `1.13` up to the latest release**.

### Requirements

- **Minecraft:** `1.20.1`
- **Fabric Loader:** `>= 0.14.21`
- **Fabric API:** `>= 0.92.2+1.20.1`
- **Recommended:** JEI / REI, Jade

### Building from Source

Requires **JDK 17+** (Java 21 supported) and Gradle:

```bash
gradle :ic2-core:check :fabric-1.20.1:check :fabric-1.20.1:build
```

The built JAR is output to `fabric-1.20.1/build/libs/`.

### Support & Disclaimer

[![Support on Boosty](https://img.shields.io/badge/Support_on-Boosty-F15F2C?style=for-the-badge&logo=boosty&logoColor=white)](https://boosty.to/ic2port)

- **Support the Port Author (Voluntary Donations):** [Boosty — boosty.to/ic2port](https://boosty.to/ic2port)
- **Disclaimer:** This is an unofficial community fan port not affiliated with the original IndustrialCraft 2 Development Team. All original IC2 textures, sounds, and classic design concepts belong to the original IC2 authors.

---

## Русский

Порт **IndustrialCraft 2 Experimental (`2.8.222-ex112`, Minecraft 1.12.2)** на **Minecraft 1.20.1 (Fabric)** с адаптацией под современные механики 1.20.1: ванильная медь, рудное сырьё с поддержкой «Удачи» и переработанными текстурами руд, отдельная вкладка достижений и встроенный иллюстрированный справочник.

> [!NOTE]
> **Бета-версия (`v0.1.0-beta`):** порт находится в активной разработке. В игре всё ещё могут встречаться баги, пограничные случаи и небольшие неточности в механиках, рецептах или балансе по сравнению с оригинальным IndustrialCraft 2 Experimental (1.12.2) — особенно в мультиплеере, длительном выживании или в сборках с другими модами. Если заметите проблему, пожалуйста, создайте Issue в этом репозитории.

### Основные возможности

- **Энергосеть (E-Net):** уровни напряжения LV/MV/HV/EV/IV (32 → 8192 EU/т), солвер проводимостей Кирхгофа с потерями в проводах, направленные трансформаторы (понижение / повышение по редстоуну), детектор- и разделительный провода, Энергохранилище / МЭСН / МФЭ / МФСУ / зарядные плиты с режимами редстоуна и Ваттметр.
- **Классические опасные механики (`config/ic2port.ini`):** плавление проводов и взрывы машин от перенапряжения, удар током от неизолированных проводов, радиация от урана/плутония/MOX (защита: костюм химзащиты, квантовая броня, защитный контейнер и таблетки от радиации), расплавление реактора и взрыв перегретого парового котла.
- **Тепло (тЕ), кинетика (кЕ), пар и 23 генератора:** угольный, геотермальный, полужидкостный, солнечный, ветряные, водяные, РИТЭГ, твердотопливный/жидкостный/электрический/радиоизотопный теплогенераторы, генератор Стирлинга, кинетические генераторы с 3D-роторами, парогенератор и репрессуризатор.
- **Руды и переработка (адаптация под 1.20.1):**
  - Ванильная медь + олово, свинец, серебро и уран в камне и глубинном сланце (переработанные текстуры руд в стиле 1.20.1).
  - Без «Шёлкового касания» выпадает **рудное сырьё** (работает «Удача») + компактные **блоки рудного сырья**, при этом сохранено классическое **удвоение 2× в дробителе** (измельчённая руда → рудопромывка → термальная центрифуга).
- **Механизмы, мультиблоки и логистика:** железная, электро- и индукционная печи, дробитель, сжиматель, экстрактор, металлоформовочная машина (3 режима), доменная печь, мультиблок коксовой батареи 3×3×3, режущая машина, утилизатор и коробки утильсырья, наполнитель, ферментер, промышленный верстак, токарный станок, буровые установки, помпа, жидкостные трубы и регуляторы, сортировщик, телепортер, катушка Теслы, загрузчик чанков, личный сейф, ресурсообменник и энергообменник.
- **Ядерные реакторы и взрывчатка:** EU-реакторы 6×3–6×9 с камерами и жидкостный реактор 5×5×5, двухфазное распределение тепла, кривая MOX, автозаправка конденсаторов, промышленный динамит (iTNT), динамит, липкий динамит и настраиваемая ядерная бомба.
- **Жидкая материя (UU):** генератор материи (с утильсырьём) → сканер → кристалл памяти / хранилище шаблонов → репликатор и сборочный стол для материи.
- **Инструменты, броня и транспорт:** шахтёрский, алмазный и иридиевый буры (3×3 / Удача III / Шёлковое касание), электропила, шахтёрский лазер, нано-сабля, обычный и электрический гаечные ключи, краник, распылитель пены, сканеры руд, энергоранцы, джетпаки (режим парения), нано- и квантовая броня с горячими клавишами (`M`, `Alt+M`, `Shift+Alt+M`, `B+Alt+M`), а также резиновая, углепластиковая и электрическая лодки.
- **Селекция и пивоварение:** 32 культуры (тиры 1–13), жёрдочки, агроанализатор, пропалыватель, средство от сорняков, автосадовник, сборщик урожая, бочка (7 сортов напитков) и кофе.
- **Встроенный справочник и достижения:**
  - **Справочник инженера IC2 (`ic2port:guide_book`):** выдаётся при первом входе (или крафтится из книги и медного слитка) — 12 глав / 36 страниц с поиском, сетками крафта 3×3, схемами цепочек, таблицами параметров, схемой безопасного реактора Mark-I и послойной схемой коксовой батареи 3×3×3.
  - **37 достижений IC2** в отдельной вкладке.
- **Интеграции и локализация:** встроенные плагины для **JEI**, **REI 12** и **Jade 11**, аутентичные звуки и 3D-рендереры, каноническая русская и английская локализация.

### Планы по версиям (Roadmap)

- **Поддержка разных версий Minecraft:** после стабилизации текущей беты для `1.20.1 (Fabric)` планируется адаптация мода под **все версии Minecraft, начиная с `1.13` и до самой последней**.

### Требования

- **Minecraft:** `1.20.1`
- **Fabric Loader:** `>= 0.14.21`
- **Fabric API:** `>= 0.92.2+1.20.1`
- **Рекомендуется:** JEI / REI, Jade

### Сборка из исходников

Требуется **JDK 17+** (поддерживается Java 21) и Gradle:

```bash
gradle :ic2-core:check :fabric-1.20.1:check :fabric-1.20.1:build
```

Собранный JAR находится в `fabric-1.20.1/build/libs/`.

### Поддержка и дисклеймер

[![Поддержать на Boosty](https://img.shields.io/badge/%D0%9F%D0%BE%D0%B4%D0%B4%D0%B5%D1%80%D0%B6%D0%B0%D1%82%D1%8C_%D0%BD%D0%B0-Boosty-F15F2C?style=for-the-badge&logo=boosty&logoColor=white)](https://boosty.to/ic2port)

- **Поддержать автора порта (добровольно):** [Boosty — boosty.to/ic2port](https://boosty.to/ic2port)
- **Дисклеймер:** Это неофициальный фанатский порт, не связанный с оригинальной командой IndustrialCraft 2. Все права на оригинальные текстуры, звуки и концепцию IC2 принадлежат их авторам.
