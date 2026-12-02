from pathlib import Path
import sys,hashlib,json,difflib,shutil
root=Path(__file__).parent
arm=sys.argv[1]
out=root/arm
snapshot=root/"candidates"/arm
snapshot.mkdir(parents=True,exist_ok=True)
records={}
diff=[]
baseline=root/"baseline"
for folder in ["backend","frontend"]:
    for f in (out/folder).rglob("*"):
        if not f.is_file():continue
        rel=f.relative_to(out)
        if any(p in {"target","node_modules","dist"} for p in rel.parts) or f.suffix==".tsbuildinfo":continue
        dest=snapshot/rel;dest.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(f,dest)
        records[rel.as_posix()]=hashlib.sha256(f.read_bytes()).hexdigest()
        before=baseline/rel
        try:
            old=before.read_text(encoding="utf-8") if before.exists() else ""
            new=f.read_text(encoding="utf-8")
            if old!=new:diff.extend(difflib.unified_diff(old.splitlines(True),new.splitlines(True),fromfile="a/"+rel.as_posix(),tofile="b/"+rel.as_posix()))
        except UnicodeError:pass
(root/f"{arm}-candidate.sha256.json").write_text(json.dumps(records,indent=2),encoding="utf-8")
(root/f"{arm}-candidate.diff").write_text("".join(diff),encoding="utf-8")
print(f"{arm}: {len(records)} files, diff {len(''.join(diff).encode())} bytes")
