> A模块来源归档：保留原阶段内容与结论；其中“当前”“待执行”等描述指原交付阶段，不代表全组当前状态。当前整合说明见[A材料入口](../../../README.md)。相对链接已按归档位置调整。

> 更新（2026-12-02）：下文是11月24日阶段准备/启动记录，不是最终状态。正式结果与方法限制见[实验A报告](../../experiments/实验A-结果报告.md)。本次已补测并完成报告；跨日和会话计量偏差仍存在。

# 实验 A 启动与环境检查实录

日期：2026-11-24，Asia/Shanghai。以下属于执行环境准备，**不计为 X/Y 的故事实现、评审或成功测量**。

## 首次技能启动：失败

使用主工程 bmad-build 的 SKILL.md，将 _bmad 和技能副本放入独立实验目录，uv 0.13.9 仅安装在本次临时工具目录。生产 lab-a-module 未改变。

入口命令（当次执行一次）：

```powershell
uv run --no-cache "D:/语音识别/代码/EBMC/EBMC-main/.tmp-lab-a-docs-20261124/experiment/X/_bmad/scripts/render_skill.py" --project-root "D:/语音识别/代码/EBMC/EBMC-main/.tmp-lab-a-docs-20261124/experiment/X" --skill "D:/语音识别/代码/EBMC/EBMC-main/.tmp-lab-a-docs-20261124/experiment/X/.agents/skills/bmad-build"
```

当次设置 UV_PYTHON=D:/Application/Python311/python.exe。退出码1；关键原始错误：

```text
error: Failed to inspect Python interpreter from provided path at `D:/Application/Python311/python.exe`
  cause: Failed to query Python interpreter
  cause: Failed to persist temporary file ... failed to persist temporary file: 拒绝访问。 (os error 5)
```

省略部分是 Windows Codex 沙箱临时文件路径；未改写错误性质。工具先自动重试持久化，再退出。没有获得成功的渲染 workflow.md，因此没有执行故事开发。

技能要求原文：“On failure (including uv being unavailable), report the command output and HALT. Do not run any workflow source directly.”
来源：C:/Users/wyt/Documents/bmad-team-project/.agents/skills/bmad-build/SKILL.md。
本次按此停止该调用，没有绕过渲染器执行源工作流。

## 环境准备修复：独立检查通过

将 TEMP/TMP 定位到当前工作区中实际可写的 .tmp-lab-a-docs-20261124/uv-runtime-temp，仅运行：

```powershell
uv --version
uv run --no-cache --no-project --python "D:/Application/Python311/python.exe" python -c 'import sys, tempfile; print(sys.version.split()[0]); print(tempfile.gettempdir())'
```

退出码0；输出 uv 0.13.9、Python3.11.0 及所设临时目录。中文路径在控制台有编码问题，不改变成功退出事实。此步骤验证 uv/Python 环境，不等于重新启动 BMAD，更不等于实验成功。

## 下一次启动

保留可写 TEMP/TMP，重新激活 bmad-build；冻结难度相当的故事、基线与统一评审表；在干净上下文分别执行两组。原代码保持不变，实验结果单独归档。
不把环境失败归因于规划深度，不计为业务失败或返工，不编造五项数值。
