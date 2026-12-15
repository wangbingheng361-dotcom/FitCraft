---
name: java-style
description: Java 代码规范（Google Java Style + 工程质量）。编写、修改、重构、评审或生成任何 Java 代码（.java 文件）——包括写测试与 Code Review——之前必用，即使用户没提"规范"二字。本文件只是 Claude Code 的加载入口，规则正文在 .agents/skills/java-style/。
---

# java-style（Claude Code 加载入口）

规则的唯一正文是 `.agents/skills/java-style/`，与 Codex 等其它代理共用。本文件不复制任何规则，避免两份内容不同步。

使用本技能时：

1. 用 Read 读取 `.agents/skills/java-style/SKILL.md`（相对仓库根目录），按其全部条款执行。
2. 按该文件"深入细节"一节的说明，在需要时读取 `.agents/skills/java-style/references/` 下的文件。
3. 交付前完成该文件 §18 的自查清单。

修改规范时只改 `.agents/skills/java-style/` 下的文件；只有技能名或触发描述变化时才同步本文件的 frontmatter。
