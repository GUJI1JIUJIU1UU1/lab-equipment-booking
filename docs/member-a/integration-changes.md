# A模块文档整合文件清单

相对于D分支提交`bb4e743`，本次只整合文档与证据：修改10份既有文档，新增72份文件（69份A来源材料、材料入口、导入清单及本文件），共82份。没有导入A实验业务代码，没有删除D文件，没有提交或推送。未执行Git分支合并，当前文件变动待人工检查。

## 修改的既有文档（10份）

| 文件 | 改动 |
| --- | --- |
| [README.md](../../README.md) | 新增A材料及工具信息入口，明确D实验主报告、A补充案例。 |
| [_bmad-output/planning-artifacts/PRD.md](../../_bmad-output/planning-artifacts/PRD.md) | 追加A局部需求与全组FR的追溯映射。 |
| [_bmad-output/planning-artifacts/architecture.md](../../_bmad-output/planning-artifacts/architecture.md) | 追加A局部ADR与共同架构的对应及适用边界。 |
| [_bmad-output/planning-artifacts/epics.md](../../_bmad-output/planning-artifacts/epics.md) | 追加A故事和验收材料入口。 |
| [_bmad-output/planning-artifacts/stories/README.md](../../_bmad-output/planning-artifacts/stories/README.md) | 追加A故事、测试与证据索引。 |
| [_bmad-output/project-context.md](../../_bmad-output/project-context.md) | 追加A局部规则与全组规则的对应说明。 |
| [decision-log.md](../../decision-log.md) | 纳入A的7条记录（D-021～027），按日期排序全部27条；保留原编号及正文。 |
| [docs/D-module-handoff.md](../../docs/D-module-handoff.md) | 追加A材料纳入后的交接说明，保留D完成状态与团队待办。 |
| [evidence/README.md](../../evidence/README.md) | 新增A来源和证据入口，区分D主实验与A补充案例。 |
| [retrospective.md](../../retrospective.md) | 保留D主报告的方法、指标和结论，文末说明A重新实施补充案例。 |

## 新增的整合说明（3份）

- [README.md](README.md)：A材料入口、编号对应及补充案例定位。
- [import-manifest.json](import-manifest.json)：69份来源文件的原路径、源提交及前后哈希。
- [integration-changes.md](integration-changes.md)：本清单。

## 新增的A来源材料（69份）

以下逐项列出，均位于`docs/member-a/source/`。Markdown增加历史范围说明并调整链接；日志仅改扩展名为`.log.txt`，内容及JSON、diff保持来源字节。完整源提交及未导入文件见导入清单。

- [source/00-提交说明.md](source/00-提交说明.md)
- [source/_bmad-output/planning-artifacts/PRD.md](source/_bmad-output/planning-artifacts/PRD.md)
- [source/_bmad-output/planning-artifacts/architecture.md](source/_bmad-output/planning-artifacts/architecture.md)
- [source/_bmad-output/planning-artifacts/epics.md](source/_bmad-output/planning-artifacts/epics.md)
- [source/_bmad-output/planning-artifacts/stories/README.md](source/_bmad-output/planning-artifacts/stories/README.md)
- [source/_bmad-output/project-context.md](source/_bmad-output/project-context.md)
- [source/decision-log.md](source/decision-log.md)
- [source/docs/A-delivery-checklist.md](source/docs/A-delivery-checklist.md)
- [source/docs/architecture-decisions.md](source/docs/architecture-decisions.md)
- [source/docs/demo-and-collaboration.md](source/docs/demo-and-collaboration.md)
- [source/docs/evidence/README.md](source/docs/evidence/README.md)
- [source/docs/evidence/backend-test.log.txt](source/docs/evidence/backend-test.log.txt)
- [source/docs/evidence/document-checks.md](source/docs/evidence/document-checks.md)
- [source/docs/evidence/frontend-build.log.txt](source/docs/evidence/frontend-build.log.txt)
- [source/docs/evidence/http-smoke.log.txt](source/docs/evidence/http-smoke.log.txt)
- [source/docs/evidence/junit-cases.json](source/docs/evidence/junit-cases.json)
- [source/docs/evidence/origins.json](source/docs/evidence/origins.json)
- [source/docs/evidence/session-record.md](source/docs/evidence/session-record.md)
- [source/docs/evidence/source-snapshot-2026-11-24.json](source/docs/evidence/source-snapshot-2026-11-24.json)
- [source/docs/evidence/surefire-summary.txt](source/docs/evidence/surefire-summary.txt)
- [source/docs/experiment-a/protocol.md](source/docs/experiment-a/protocol.md)
- [source/docs/experiment-a/startup-record.md](source/docs/experiment-a/startup-record.md)
- [source/docs/review-and-handoff.md](source/docs/review-and-handoff.md)
- [source/docs/stories-and-acceptance.md](source/docs/stories-and-acceptance.md)
- [source/docs/traceability.md](source/docs/traceability.md)
- [source/experiments/artifacts/X-baseline.json](source/experiments/artifacts/X-baseline.json)
- [source/experiments/artifacts/X-candidate.diff](source/experiments/artifacts/X-candidate.diff)
- [source/experiments/artifacts/X-candidate.sha256.json](source/experiments/artifacts/X-candidate.sha256.json)
- [source/experiments/artifacts/X/evidence/backend-stall-thread-dump-elevated.log.txt](source/experiments/artifacts/X/evidence/backend-stall-thread-dump-elevated.log.txt)
- [source/experiments/artifacts/X/evidence/backend-stall-thread-dump.log.txt](source/experiments/artifacts/X/evidence/backend-stall-thread-dump.log.txt)
- [source/experiments/artifacts/X/evidence/backend-test-agent-stall.log.txt](source/experiments/artifacts/X/evidence/backend-test-agent-stall.log.txt)
- [source/experiments/artifacts/X/evidence/backend-test-encoding-failure.log.txt](source/experiments/artifacts/X/evidence/backend-test-encoding-failure.log.txt)
- [source/experiments/artifacts/X/evidence/backend-test-initial.log.txt](source/experiments/artifacts/X/evidence/backend-test-initial.log.txt)
- [source/experiments/artifacts/X/evidence/backend-test-sandbox-stall.log.txt](source/experiments/artifacts/X/evidence/backend-test-sandbox-stall.log.txt)
- [source/experiments/artifacts/X/evidence/backend-test.log.txt](source/experiments/artifacts/X/evidence/backend-test.log.txt)
- [source/experiments/artifacts/X/evidence/component-state.log.txt](source/experiments/artifacts/X/evidence/component-state.log.txt)
- [source/experiments/artifacts/X/evidence/frontend-build.log.txt](source/experiments/artifacts/X/evidence/frontend-build.log.txt)
- [source/experiments/artifacts/X/evidence/frontend-npm-ci-online.log.txt](source/experiments/artifacts/X/evidence/frontend-npm-ci-online.log.txt)
- [source/experiments/artifacts/X/evidence/frontend-npm-ci.log.txt](source/experiments/artifacts/X/evidence/frontend-npm-ci.log.txt)
- [source/experiments/artifacts/X/evidence/verification.txt](source/experiments/artifacts/X/evidence/verification.txt)
- [source/experiments/artifacts/Y-baseline.json](source/experiments/artifacts/Y-baseline.json)
- [source/experiments/artifacts/Y-candidate.diff](source/experiments/artifacts/Y-candidate.diff)
- [source/experiments/artifacts/Y-candidate.sha256.json](source/experiments/artifacts/Y-candidate.sha256.json)
- [source/experiments/artifacts/Y/evidence/backend-baseline.log.txt](source/experiments/artifacts/Y/evidence/backend-baseline.log.txt)
- [source/experiments/artifacts/Y/evidence/backend-test-report.txt](source/experiments/artifacts/Y/evidence/backend-test-report.txt)
- [source/experiments/artifacts/Y/evidence/backend-tests-first-run.log.txt](source/experiments/artifacts/Y/evidence/backend-tests-first-run.log.txt)
- [source/experiments/artifacts/Y/evidence/backend-tests-no-fork.log.txt](source/experiments/artifacts/Y/evidence/backend-tests-no-fork.log.txt)
- [source/experiments/artifacts/Y/evidence/backend-tests.log.txt](source/experiments/artifacts/Y/evidence/backend-tests.log.txt)
- [source/experiments/artifacts/Y/evidence/component-state.log.txt](source/experiments/artifacts/Y/evidence/component-state.log.txt)
- [source/experiments/artifacts/Y/evidence/frontend-build.log.txt](source/experiments/artifacts/Y/evidence/frontend-build.log.txt)
- [source/experiments/artifacts/Y/evidence/verification.log.txt](source/experiments/artifacts/Y/evidence/verification.log.txt)
- [source/experiments/artifacts/preregistration.md](source/experiments/artifacts/preregistration.md)
- [source/experiments/artifacts/review-standard.md](source/experiments/artifacts/review-standard.md)
- [source/experiments/artifacts/review-triage.md](source/experiments/artifacts/review-triage.md)
- [source/experiments/artifacts/session-records/README.md](source/experiments/artifacts/session-records/README.md)
- [source/experiments/artifacts/session-records/X-initial-candidate.sha256.json](source/experiments/artifacts/session-records/X-initial-candidate.sha256.json)
- [source/experiments/artifacts/session-records/X-spec-before-review.md](source/experiments/artifacts/session-records/X-spec-before-review.md)
- [source/experiments/artifacts/session-records/Y-initial-candidate.sha256.json](source/experiments/artifacts/session-records/Y-initial-candidate.sha256.json)
- [source/experiments/artifacts/validation/X/contract-test.log.txt](source/experiments/artifacts/validation/X/contract-test.log.txt)
- [source/experiments/artifacts/validation/X/final-test.log.txt](source/experiments/artifacts/validation/X/final-test.log.txt)
- [source/experiments/artifacts/validation/X/type-probe.log.txt](source/experiments/artifacts/validation/X/type-probe.log.txt)
- [source/experiments/artifacts/validation/Y/contract-test.log.txt](source/experiments/artifacts/validation/Y/contract-test.log.txt)
- [source/experiments/artifacts/validation/Y/final-test.log.txt](source/experiments/artifacts/validation/Y/final-test.log.txt)
- [source/experiments/artifacts/validation/Y/type-probe.log.txt](source/experiments/artifacts/validation/Y/type-probe.log.txt)
- [source/experiments/redactions.json](source/experiments/redactions.json)
- [source/experiments/results.json](source/experiments/results.json)
- [source/experiments/复现说明.md](source/experiments/复现说明.md)
- [source/experiments/实验A-结果报告.md](source/experiments/实验A-结果报告.md)
- [source/retrospective.md](source/retrospective.md)
