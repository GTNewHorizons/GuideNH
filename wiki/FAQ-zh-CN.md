[English](FAQ)

# 常见问题

## 我应该在哪里编辑内置运行时指南？

编辑 `wiki/resourcepack/assets/` 下的 UTF-8 页面。单独加载示例资源包，或使用 [实时预览](Live-Preview-zh-CN)；构建模组不会自动打包这些文件。

## 未打包进 JAR 的客户端本地指南应放置于何处？

放置于 `config/guidenh/DefaultGuide/<modid>/guidenh/` 目录下。该运行时目录会在客户端自动创建，并使用不带外层 `assets/` 的原生命名空间根布局。

## 为什么仓库同时包含 Wiki 页面与运行时 Markdown 页面？

`wiki/*.md` 下的文件是面向读者的 GitHub Wiki 文档；`wiki/resourcepack/...` 下的文件则是 GuideNH 在游戏内实际加载的运行时指南页面。

## 两处文档能否复用同一份 Markdown？

不能直接复用。运行时指南 Markdown 可能包含 GitHub Wiki 无法解析的 GuideNH 专用 MDX 标签。应将运行时语法保留在运行时指南目录中，在 Wiki 文档中仅通过代码围栏进行展示。

## 如何快速预览指南修改？

在游戏启动配置中添加 [实时预览](Live-Preview-zh-CN) 说明的 JVM 参数，然后编辑配置的源目录。需要自动打开指南时，再设置 `guideme.showOnStartup`。
