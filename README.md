<p align="center">
  <img src="docs/banner.png" alt="Industrial Craft 2 — Fabric" width="100%" />
</p>

<p align="center">
  Faithful community port of <b>IndustrialCraft 2 Experimental (1.12.2)</b> to <b>Minecraft 1.20.1 (Fabric)</b>.
</p>

<p align="center">
  <a href="https://github.com/izezo/industrial-craft-2-fabric/releases">
    <img src="https://img.shields.io/github/v/release/izezo/industrial-craft-2-fabric?include_prereleases&style=for-the-badge&label=Release&color=2EA043" alt="Latest Release" />
  </a>
  <a href="https://github.com/izezo/industrial-craft-2-fabric/releases">
    <img src="https://img.shields.io/github/downloads/izezo/industrial-craft-2-fabric/total?style=for-the-badge&color=1F6FEB" alt="Downloads" />
  </a>
  <img src="https://img.shields.io/badge/Minecraft-1.20.1-3C8527?style=for-the-badge" alt="Minecraft 1.20.1" />
  <img src="https://img.shields.io/badge/Loader-Fabric-DBD0B4?style=for-the-badge" alt="Fabric" />
  <a href="https://boosty.to/ic2port">
    <img src="https://img.shields.io/badge/Support-Boosty-F15F2C?style=for-the-badge&logo=boosty&logoColor=white" alt="Support on Boosty" />
  </a>
</p>

<p align="center">
  <a href="#english">English</a> · <a href="#русский">Русский</a> · <a href="https://github.com/izezo/industrial-craft-2-fabric/releases">Downloads</a> · <a href="https://boosty.to/ic2port">Boosty</a>
</p>

---

## English

A faithful port of **IndustrialCraft 2 Experimental (`2.8.222-ex112`)** to **Minecraft 1.20.1 (Fabric)** — preserving classic EU mechanics, voltage hazards, reactors, UU-Matter, and crops while integrating naturally with modern 1.20.1 gameplay and the Fabric ecosystem.

> [!NOTE]
> **Release Candidate (`v0.9.3-RC`):** Feature-complete and ready for survival & multiplayer testing. If you find any bug or discrepancy with IC2 Experimental 1.12.2, please open an [Issue](https://github.com/izezo/industrial-craft-2-fabric/issues).

### Highlights

| Area | What's Included |
| :--- | :--- |
| **Energy Network (E-Net)** | LV → IV voltage tiers (`32`–`8192 EU/t`), Kirchhoff conductance solver with cable loss, directional transformers, BatBox / CESU / MFE / MFSU / Chargepads, detector & splitter cables, EU Reader. |
| **Power Generation (23)** | Coal, Geothermal, Semifluid, Solar, Wind, Water, RTG, Heat (hU), Kinetic (kU) with 3D rotating rotors, Stirling, Copper Boiler, Steam Generator & Repressurizer. |
| **Processing & Multiblocks** | Macerator, Compressor, Extractor, Ore Washer, Thermal Centrifuge, Metal Former, Blast Furnace, 3×3×3 Coke Kiln (with automated Hatch), Block Cutter, Recycler, Canner/Bottler, Fermenter, Lathe, Industrial Workbench. |
| **Nuclear & UU-Matter** | 6×3–6×9 EU & 5×5×5 Fluid Reactors, 2-phase heat distribution, MOX heat scaling, RCI auto-injectors, configurable Nuke; Mass Fabricator → Scanner → Pattern Storage → Replicator & UU Assembly Bench. |
| **Tools, Armor & Transport** | Mining / Diamond / Iridium Drills, Chainsaw, Mining Laser, Nano Saber, Classic & Electric Wrenches, OD/OV Scanners, CF Sprayer, Jetpacks (Hover Mode), Nano & Quantum Armor, Rubber / Carbon / Electric Boats. |
| **Logistics & Utility** | Miners & Advanced Miner, Pump, Fluid Pipes & Regulators, Sorting Machine, Batch Crafter, Teleporter, Tesla Coil, Chunk Loader, Personal Safe, Trade-O-Mat, Energy-O-Mat. |
| **Agriculture & Brewing** | 32 cross-breedable crops (tiers 1–13), Cropnalyzer, Weed-EX, Cropmatron, Crop Harvester, Booze Barrel (7 brews), and Coffee. |
| **1.20.1 Modernization** | Vanilla Copper, Deepslate & Raw Ores (Fortune + 2× Macerator), Armor Trims, 26 dungeon chest loot tables (classic + Ancient City, Bastions, etc.), 37 Advancements, and an illustrated **Engineer's Manual** (`ic2port:guide_book`). |

### Classic Hazards & Configuration

All classic IC2 hazards — overvoltage explosions, uninsulated wire electrocution, radiation, reactor meltdowns, dry-boiler explosions, and nukes — are faithfully implemented and configurable via **`config/ic2port.ini`** or the in-game **ModMenu** config screen. Server admins can reload config live with `/reload`.

### Ecosystem Compatibility

- **Recipe Viewers & Tooltips:** Native **JEI** (also loaded by **EMI**), **REI 12**, and **Jade 11** plugins.
- **Modpack Interop:** Fabric Transfer API (`ItemStorage`, `FluidStorage`) and ~400 conventional `c:*` tags for ores, raw materials, ingots, dusts, plates, wrenches, and fluids.
- **Performance Mods:** Compatible with **Sodium**, **Iris**, **Indium**, and **Lithium**.
- **Languages:** Complete **English (`en_us`)** and **Russian (`ru_ru`)** localizations.

### Requirements

- **Minecraft:** `1.20.1`
- **Fabric Loader:** `>= 0.14.21`
- **Fabric API:** `>= 0.92.2+1.20.1`
- **Recommended:** JEI / REI / EMI, Jade, ModMenu

### Building from Source

Requires **JDK 17+** and Gradle:

```bash
gradle :ic2-core:check :fabric-1.20.1:check :fabric-1.20.1:build
```

The built JAR is output to `fabric-1.20.1/build/libs/`.

### Roadmap & Support

- **Multi-Version Roadmap:** After `1.20.1 (Fabric)` reaches `v1.0.0`, ports are planned across Minecraft versions from `1.14` to the latest release.
- **Support the Author:** Voluntary donations on [Boosty (`boosty.to/ic2port`)](https://boosty.to/ic2port).
- **Disclaimer:** Unofficial community fan port, not affiliated with the original IndustrialCraft 2 Development Team. All original IC2 textures, sounds, and classic design concepts belong to their respective authors.

---

## Русский

Аутентичный порт **IndustrialCraft 2 Experimental (`2.8.222-ex112`)** на **Minecraft 1.20.1 (Fabric)** — с сохранением классической энергосети EU, опасных механик, ядерных реакторов, жидкой материи и селекции, аккуратно встроенный в современный геймплей 1.20.1 и экосистему Fabric.

> [!NOTE]
> **Release Candidate (`v0.9.3-RC`):** порт функционально завершён и готов к выживанию и мультиплееру. Если встретите баг или расхождение с IC2 Experimental 1.12.2 — откройте [Issue](https://github.com/izezo/industrial-craft-2-fabric/issues).

### Основные возможности

| Раздел | Что входит |
| :--- | :--- |
| **Энергосеть (E-Net)** | Тиры напряжения LV → IV (`32`–`8192 EU/т`), солвер проводимостей Кирхгофа с потерями, трансформаторы, Энергохранилище / МЭСН / МФЭ / МФСУ / зарядные плиты, детектор- и разделительный провода, Ваттметр. |
| **Генерация (23 блока)** | Угольный, геотермальный, полужидкостный, солнечный, ветряные, водяные, РИТЭГ, теплогенераторы (тЕ), кинетические генераторы (кЕ) с 3D-роторами, Стирлинг, парогенератор и репрессуризатор. |
| **Переработка и мультиблоки** | Дробитель, сжиматель, экстрактор, рудопромывка, термальная центрифуга, металлоформовка, доменная печь, коксовая батарея 3×3×3 (с автоматизацией через люк), режущая машина, утилизатор, наполнитель, ферментер, токарный станок, промышленный верстак. |
| **Реакторы и UU-материя** | EU-реакторы 6×3–6×9 и жидкостный реактор 5×5×5, двухфазное распределение тепла, кривая MOX, автозаправка конденсаторов, настраиваемая ядерная бомба; генератор материи → сканер → хранилище шаблонов → репликатор. |
| **Инструменты, броня, транспорт** | Шахтёрский, алмазный и иридиевый буры, электропила, шахтёрский лазер, нано-сабля, обычный и электроключ, сканеры OD/OV, распылитель пены, джетпаки (режим парения), нано- и квантовая броня, резиновая / углепластиковая / электролодка. |
| **Логистика и утилиты** | Буровые установки, помпа, жидкостные трубы и регуляторы, сортировщик, пакетный крафтер, телепортер, катушка Теслы, загрузчик чанков, личный сейф, ресурсо- и энергообменник. |
| **Селекция и пивоварение** | 32 культуры (тиры 1–13), агроанализатор, Weed-EX, автосадовник, сборщик урожая, бочка (7 сортов напитков) и кофе. |
| **Интеграция с 1.20.1** | Ванильная медь, глубинные и сырые руды («Удача» + удвоение 2× в дробителе), отделка брони, 26 таблиц лута данжей (классические + Древний город, Бастионы и др.), 37 достижений и **Справочник инженера** (`ic2port:guide_book`). |

### Опасные механики и настройки

Перенапряжение и взрывы машин, удар током от голых проводов, радиация, расплавление реактора, взрыв сухого котла и ядерная бомба работают по классике и гибко настраиваются через **`config/ic2port.ini`** или экран настроек в **ModMenu**. На сервере конфиг перечитывается на лету командой `/reload`.

### Совместимость с модами

- **Просмотр рецептов и подсказки:** нативные плагины **JEI** (подхватывается **EMI**), **REI 12** и **Jade 11**.
- **Сборки и трубы:** Fabric Transfer API (`ItemStorage`, `FluidStorage`) и ~400 конвенционных тегов `c:*` (руды, сырьё, слитки, пыли, пластины, ключи, жидкости).
- **Оптимизаторы:** полная совместимость с **Sodium**, **Iris**, **Indium** и **Lithium**.
- **Языки:** полная **английская (`en_us`)** и **русская (`ru_ru`)** локализации.

### Требования

- **Minecraft:** `1.20.1`
- **Fabric Loader:** `>= 0.14.21`
- **Fabric API:** `>= 0.92.2+1.20.1`
- **Рекомендуется:** JEI / REI / EMI, Jade, ModMenu

### Сборка из исходников

Требуется **JDK 17+** и Gradle:

```bash
gradle :ic2-core:check :fabric-1.20.1:check :fabric-1.20.1:build
```

Собранный JAR находится в `fabric-1.20.1/build/libs/`.

### Планы и поддержка

- **Другие версии Minecraft:** после релиза `v1.0.0` для `1.20.1 (Fabric)` планируется адаптация под версии от `1.14` до актуальной.
- **Поддержать автора:** добровольная поддержка на [Boosty (`boosty.to/ic2port`)](https://boosty.to/ic2port).
- **Дисклеймер:** неофициальный фанатский порт, не связанный с оригинальной командой IndustrialCraft 2. Все права на оригинальные текстуры, звуки и концепцию IC2 принадлежат их авторам.
