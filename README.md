<p align="center">
    <img width="690" src="./src/main/resources/assets/logo.png" alt="GuideNH" style="image-rendering: pixelated;">
</p>
<hr>
<p align="center">
    <img src="https://img.shields.io/badge/Available%20for-MC%201.7.10-c70039" alt="Supported Minecraft Version">
    <img src="https://img.shields.io/badge/Forge-10.13.4.1614-f6a21a" alt="Supported Forge Version">
    <img src="https://img.shields.io/badge/license-LGPL--3.0-green" alt="License">
</p>

<p align="center">
    <a href="README.md">English</a> |
    <a href="README_zh.md">简体中文</a>
</p>

## **Introduction**

* <span style="color: #ff6600;">GuideNH</span> is an in-game guide framework for Minecraft **1.7.10**
* It ports and extends GuideME-style Markdown documentation for GTNH-era modpacks.
* It is designed for authoring rich guide books directly from resource-pack style Markdown files.
* The [GuideNH online editor](https://www.gtnewhorizons.com/GuideNH) can import, edit, and preview guide folders or ZIP archives in a browser. See the [GTNH contribution guidelines](https://github.com/GTNewHorizons/.github/blob/main/CONTRIBUTING.md) for authoring guidance.

## Required Dependencies

* [GTNHLib (>= 0.11.16)](https://github.com/GTNewHorizons/GTNHLib)

## **Features**

* Markdown pages with YAML frontmatter, navigation metadata, categories, anchors, tables, footnotes, Mermaid, LaTeX, charts, and highlighted text.
* MDX-style runtime tags such as `<ItemLink>`, `<ItemImage>`, `<FluidLink>`, `<FluidImage>`, `<Recipe>`, `<GameScene>`, `<ContentTabs>`, `<BlockStats>`, `<Tooltip>`, `<KeyBind>`, and `<PlayerName>`.
* Interactive 3D GameScene previews with block/entity placement, StructureLib import, Ponder playback, layer sliders, grid controls, annotations, and block statistics.
* Live guide editing mode with split editor/preview, toolbar actions, debounced saving, external-change handling, and resource-pack page creation.
* Multi-language guide folders with fallback, item and fluid index navigation, search, server integration, and resource reload support.
* On first open, read the Welcome tab and select **Next** to configure the guide. The gear button opens the Settings tab directly. Preview the welcome page as you adjust the reading layout, choose the guide language, and configure shortcuts and scene scrolling.
* [GUI capture](wiki/GUI-Capture.md) with snapping, enclosing selections and erasure, PNG export up to 32x, animation recording, scheduling, and configurable batch outputs.

## **Authors**

- Programmer: `HFstudio`
- Upstream inspiration: [GuideME](https://github.com/AppliedEnergistics/GuideME)

## **License**

- Code: [LGPL-3.0](LICENSE.txt)
- Bundled third-party libraries keep their own licenses.

## **Wiki**

* [English Wiki](wiki/Home-en-US.md)
* [中文 Wiki](wiki/Home-zh-CN.md)
* [Structure Export](wiki/Structure-Export.md)
* [Runtime example resource pack](wiki/resourcepack)

## **Quick Start**

Install GuideNH and GTNHLib in the client's `mods/` directory. Guide authors can use the [online editor](https://www.gtnewhorizons.com/GuideNH) or edit UTF-8 Markdown directly.

In game:

* Press `G` to open the guide home page.
* Hold `G` while hovering an indexed item or a recognized fluid display/container to jump to its guide entry.
* Press `F3+T` to reload edited guide resources.

## **DefaultGuide**

GuideNH automatically creates `config/guidenh/DefaultGuide/` on the client.
It also supports `config/guidenh/DefaultGuide.zip` as a standard full resource pack, and the zip is preferred when both exist.

This directory uses a native namespace-root layout:

```text
config/guidenh/DefaultGuide/
`-- <modid>/
    `-- guidenh/
        |-- assets/
        |   `-- shared_structure.snbt
        |-- _en_us/
        |   `-- index.md
        `-- _zh_cn/
            `-- index.md
```

The directory starts empty. Place custom pages and assets in this directory when configuring a client-side default guide source.

When using `DefaultGuide.zip`, follow the standard full resource-pack layout:

```text
config/guidenh/DefaultGuide.zip
`-- assets/
    `-- <modid>/
        `-- guidenh/
            |-- assets/
            |-- _en_us/
            `-- _zh_cn/
```

`wiki/resourcepack/` remains the repository example resource pack. It keeps the outer `assets/` directory because it is
used for documentation and example resource packs.

## **Authoring Example**

```md
---
navigation:
  title: Machines
  parent: index.md
author: GuideNH
date: 2026-05-10
---

# Machines

Press <KeyBind action="key.attack" /> to interact.

<GameScene width="220" height="150" interactive={true}>
  <Block id="minecraft:furnace" />
  <BlockStats corner="topRight" maxWidth="120" maxHeight="72" />
</GameScene>
```

## **Development**

Example guide sources are in `wiki/resourcepack/assets/`; see [Live Preview](wiki/Live-Preview.md) for authoring. Mod extension APIs are documented in [Developer Integration](wiki/Developer-Integration.md).

```powershell
.\gradlew.bat spotlessApply
.\gradlew.bat build
.\gradlew.bat runClient
```

## **Credits**

Thanks to Persephone for providing the icon textures.

Thanks to the following developers for their contributions to GuideNH:

<a href="https://github.com/GTNewHorizons/GuideNH/graphs/contributors">
  <img src="https://contrib.rocks/image?repo=GTNewHorizons/GuideNH&max=1000" alt="contributors" />
</a>

GuideNH is based on ideas from [GuideME](https://github.com/AppliedEnergistics/GuideME), distributed under LGPL-3.0.
It also uses open-source libraries including SnakeYAML, Apache Lucene, Apache Commons Lang, FlatBuffers Java, and JLaTeXMath.
