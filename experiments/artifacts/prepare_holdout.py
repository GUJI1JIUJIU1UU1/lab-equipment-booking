from pathlib import Path
import re
root=Path(__file__).parent
source=Path(r"C:/Users/wyt/Documents/Codex/2026-11-14/https-github-com-guji1jiujiu1uu1-bmad-team/outputs/成员A-完整源码/lab-a-module/backend/src/test/java/com/lab/share/auth/AccountIntegrationTest.java").read_text(encoding="utf-8")
starts=[m.start() for m in re.finditer(r"  @Test\n",source)]
prefix=source[:starts[0]]
helper=source[source.index("  private void register("):]
blocks=[]
for i,start in enumerate(starts):
    end=starts[i+1] if i+1<len(starts) else source.index("  private void register(")
    chunk=source[start:end]
    name=re.search(r"void (\w+)\(",chunk).group(1)
    blocks.append((name,chunk))
excluded={
"X":{"onlyAdminManagesUsersAndAdminCannotBeDisabled","disablingRevokesAllTokensAndReenableRequiresNewLoginWithoutDeletingHistory","malformedJsonAndInvalidIdsReturn400RatherThan500"},
"Y":{"profileOnlyChangesAuthenticatedUsersAllowedFieldsAndPersists"}
}
for arm in ["X","Y"]:
    content=prefix+"".join(c for n,c in blocks if n not in excluded[arm])+helper
    content=content.replace("class AccountIntegrationTest","class ContractHoldoutIntegrationTest")
    d=root/"holdout"/arm/"com/lab/share/auth";d.mkdir(parents=True,exist_ok=True)
    (d/"ContractHoldoutIntegrationTest.java").write_text(content,encoding="utf-8")
    print(arm,len([n for n,c in blocks if n not in excluded[arm]]))
