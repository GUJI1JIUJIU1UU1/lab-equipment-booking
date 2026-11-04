# 软件项目管理课程项目

项目处于选题阶段。仓库已配置 BMAD v6.12.1，并为课程交付物预留了位置。当前的文档表头和空目录表示待开展的工作。

## BMAD 开发环境

本仓库使用 Codex 作为 AI 编程工具。BMAD 的角色、工作流和配置随 Git 分发，安装版本见[项目安装清单](_bmad/_config/manifest.yaml)。下表区分本机实测版本和队友电脑的配置要求。

| 工具 | Windows 实测版本 | 用途与要求 |
| --- | --- | --- |
| BMAD Core、BMad Method | 6.12.1 | 与讲义版本一致。克隆本仓库后即可使用已有项目配置。 |
| Node.js / npm | 24.18.0 / 11.16.0 | 安装或重配 BMAD 时使用 `npx`，官方安装器要求 Node.js 20.12 及以上。 |
| Python | 3.12.9 | BMAD 配置脚本要求 Python 3.11 及以上。本项目在 [`.python-version`](.python-version) 中固定已验证的 3.12.9。 |
| uv | 0.11.28 | 运行 BMAD 的 Python 脚本，按脚本声明准备依赖。 |
| Git | 2.55.0.windows.2 | 克隆仓库、协作提交和查看产物历史。 |

### 每台开发机首次配置

准备 Git 和可用的 Codex，克隆仓库并进入含本 README 的目录。已有 uv 的电脑可直接执行下面的命令。新电脑可按[官方安装说明](https://docs.astral.sh/uv/getting-started/installation/)安装 uv；已装 pipx 的电脑也可用 `pipx install uv==0.11.28` 安装本项目实测版本。

以下命令适用于 Windows PowerShell 和 Linux 终端。uv 在项目根目录读取 `.python-version`，优先使用本机可用的匹配解释器；首次使用可能需要联网获取 Python 或脚本依赖。

```shell
uv --version
uv run --python 3.12.9 python --version
uv run _bmad/scripts/resolve_config.py --project-root . --key core.communication_language
uv run .agents/skills/bmad-sprint-planning/scripts/sprint_plan.py validate --status-file _bmad-output/implementation-artifacts/sprint-status.yaml
```

版本检查应显示 `Python 3.12.9`，配置检查应返回 `Chinese`。最后一条会按冲刺脚本声明的依赖准备独立环境，加载 `ruamel.yaml` 并校验状态文件。`"ok": true` 表示脚本执行成功。选题阶段的空表会同时返回 `"valid": false` 和 `development_status is empty`；实际冲刺开始后，校验结果取决于表的内容。其他技能的依赖在首次使用时按需准备。

用 Codex 打开仓库根目录，在新会话的技能菜单中选择 `bmad-help`。它能读取当前项目并给出工作流建议，即完成接入。本地运行只需配置本机；如果在实验室服务器上实际运行 Codex 或脚本，再在服务器自己的用户目录克隆仓库，执行同一组命令。

### 业务应用的环境

当前处于选题阶段，尚无业务应用依赖。BMAD 的脚本通过 `uv run` 使用各自声明的依赖，无需手工激活虚拟环境。若业务应用选用 Python，将在实现阶段提交它自己的依赖清单或锁文件，并在“运行与测试”中记录业务环境的安装与启动命令。

<details>
<summary>在空目录重建同版本 BMAD 配置</summary>

从空目录重建时，准备 Node.js 20.12+ 和 npm，在目标目录运行官方安装器，选择 BMad Method 模块及 Codex 集成。已有仓库携带安装结果。上游首页还列出 v7 预览版的 Skills CLI 和插件市场入口，本项目沿用讲义的 v6.12.1 安装路径。

```powershell
npx.cmd --yes bmad-method@6.12.1 install
```

Linux 使用 `npx --yes bmad-method@6.12.1 install`。

[BMAD v6.12.1 安装说明](https://github.com/bmad-code-org/BMAD-METHOD/blob/v6.12.1/docs/start/install-bmad.md) · [uv 脚本环境说明](https://docs.astral.sh/uv/guides/scripts/)

</details>

## 仓库目录

| 目录 | 用途 |
| --- | --- |
| [`.agents/skills/`](.agents/skills/) | Codex 从这里读取 BMAD 的角色和工作流。每个技能有自己的目录，入口文件是 `SKILL.md`。 |
| [`_bmad/`](_bmad/) | BMAD 的运行配置、模块清单和配套脚本。子目录说明见下方。 |
| [`_bmad-output/`](_bmad-output/) | 团队在 BMAD 流程中形成的项目文档。`project-context.md` 位于这一层，供不同角色共用。 |
| ↳ [`planning-artifacts/`](_bmad-output/planning-artifacts/) | 规划文档，包括产品简报、需求规格、架构决策和史诗。 |
| ↳ [`planning-artifacts/stories/`](_bmad-output/planning-artifacts/stories/) | 用户故事、前置依赖和验收条件。每个故事对应一项可以单独验收的用户目标。 |
| ↳ [`implementation-artifacts/`](_bmad-output/implementation-artifacts/) | 实施阶段的记录，目前预留了冲刺状态文件。 |
| [`evidence/`](evidence/) | 关键 AI 会话的原始证据，包括提示词、追问和答复。根目录的决策日志记录团队依据这些答复作出的判断。 |
| [`src/`](src/) | 业务应用的源代码。 |
| [`tests/`](tests/) | 业务应用的自动化测试，包括故事验收和非功能需求验证。 |
| [`demo/`](demo/) | 最终演示录屏的位置。 |
| [`third-party/`](third-party/) | 随项目分发的第三方许可文件，目前包含 BMAD 的许可证。 |

<details>
<summary>展开查看 <code>_bmad/</code> 各子目录</summary>

| 路径 | 用途 |
| --- | --- |
| [`_config/`](_bmad/_config/) | 安装清单。`manifest.yaml` 记录版本、模块和适配工具，同目录的 CSV 列出技能、文件和帮助条目。 |
| [`core/`](_bmad/core/) | BMAD 通用模块的配置和帮助目录。 |
| [`bmm/`](_bmad/bmm/) | BMad Method 方法模块的配置和工作流目录，包含规划与实施产物的默认位置。 |
| [`core/v6-shims/`](_bmad/core/v6-shims/) 和 [`bmm/v6-shims/`](_bmad/bmm/v6-shims/) | 两个模块各自的旧版技能名称兼容说明。 |
| [`custom/`](_bmad/custom/) | 团队共享的自定义配置。目前的对话语言和文档语言为中文。 |
| [`scripts/`](_bmad/scripts/) | BMAD 自带的 Python 脚本，用于读取配置、准备工作流和维护过程记录。 |
| [`render/`](_bmad/render/) | 工作流运行时生成的临时文件。 |

基础配置文件位于 [`_bmad/config.toml`](_bmad/config.toml)。

</details>

<details>
<summary>展开查看 <code>.agents/skills/</code> 中的角色和工作流</summary>

以下名称均省略共同前缀 `bmad-`。例如，`prd` 对应 `.agents/skills/bmad-prd/`。

| 用途 | 技能目录与职责 |
| --- | --- |
| AI 角色 | `agent-analyst` 分析业务，`agent-pm` 梳理产品需求，`agent-architect` 设计架构，`agent-dev` 负责开发，`agent-ux-designer` 设计交互。 |
| 选题与调研 | `brainstorming` 收集想法，`forge-idea` 质疑并检验早期设想，`deep-recon` 调研具体问题，`prfaq` 从预期用户价值反推产品设想。 |
| 需求与设计 | `product-brief` 形成产品简报，`prd` 编写需求规格，`ux` 描述交互，`architecture` 记录架构决策，`spec` 提炼实现规格，`project-context` 维护项目约定。 |
| 拆分与排期 | `create-epics-and-stories` 拆分史诗和故事，`sprint-planning` 检查开工条件并生成冲刺状态。 |
| 开发与验证 | `build` 实现工作项，`build-auto` 自动执行开发流程，`code-review` 评审代码，`qa-generate-e2e-tests` 生成端到端测试，`walkthrough` 帮助人工核验改动。 |
| 变更与复盘 | `correct-course` 分析中途变更，`retrospective` 汇总已完成工作的结果和经验。 |
| 通用支持 | `help` 查找适用流程，`customize` 调整配置，`party-mode` 汇集多个角色的意见，`advanced-elicitation` 深入检视已有回答，`review` 审阅指定材料。 |

技能内部按需带有 `steps/`（执行步骤）、`templates/`（模板）、`references/`（参考说明）、`assets/`（配套资料）、`agents/`（角色定义）、`types/`（调研类型）或 `review-prompts/`（评审提示词）。其中的 `scripts/tests/` 和 `fixtures/` 用于测试技能自身；课程项目的业务测试位于仓库根目录的 [`tests/`](tests/)。

</details>

## 课程讲义第 33 页 · 十项产物

| 序号 | 产物与位置 | 内容 |
| --- | --- | --- |
| 1 | [产品简报 · product-brief.md](_bmad-output/planning-artifacts/product-brief.md) | 问题、目标用户、成功度量和范围外事项。 |
| 2 | [需求规格 · PRD.md](_bmad-output/planning-artifacts/PRD.md) | 带编号的功能需求（FR）、可测的非功能需求（NFR）及范围边界。 |
| 3 | [架构文档 · architecture.md](_bmad-output/planning-artifacts/architecture.md) | 架构决策记录（ADR），包括采用方案、被否决的备选方案及理由。 |
| 4 | [史诗 · epics.md](_bmad-output/planning-artifacts/epics.md) · [用户故事 · stories/](_bmad-output/planning-artifacts/stories/README.md) | 史诗归纳用户目标，故事把目标拆为有明确验收条件的工作项。 |
| 5 | [项目约定 · project-context.md](_bmad-output/project-context.md) | 技术栈和版本，以及不同角色在实现、评审时共同遵循的规则。 |
| 6 | [冲刺状态 · sprint-status.yaml](_bmad-output/implementation-artifacts/sprint-status.yaml) | 跟踪故事的实际状态，Git 提交历史保留状态变化。 |
| 7 | [源码 · src/](src/) · [测试 · tests/](tests/) | 业务实现、可复跑的测试，以及各项非功能需求的验证依据。 |
| 8 | [人机决策日志 · decision-log.md](decision-log.md) | AI 建议、团队的判断与依据、受影响的产物和事后验证，对应原始记录见[会话证据索引](evidence/README.md)。 |
| 9 | [项目复盘 · retrospective.md](retrospective.md) | 度量结果、实验 A 的规划深度对照结论、实验 B 的变更影响分析。 |
| 10 | [项目首页 · README.md](README.md) · [演示录屏 · demo/](demo/) | 首页汇集运行方式、团队分工和 AI 使用声明，录屏目录用于存放 10 分钟演示。 |

## 运行与测试

业务应用尚未实现。

## 团队分工

| 成员 | 职责 | 贡献 |
| --- | --- | --- |

## AI 使用声明

仓库初始化和文档骨架整理使用了 Codex。BMAD 版本为 6.12.1。初始化所用模型的具体版本未记录。

BMAD 自带文件适用[上游许可证](third-party/BMAD-LICENSE.txt)。
