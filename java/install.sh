#!/usr/bin/env bash
# Installs the Java part of Zomboid Fixes B42 into the game folder, or removes it. Close the game first.
#   java/install.sh install     (shipped as install.bash) copy zfix-agent.jar to <game>/ZomboidFixesB42/ (java.ini only when there is none, so
#                               your choices stay) and add -javaagent right after PZ Optimization's
#   java/install.sh uninstall   take the argument out and delete <game>/ZomboidFixesB42/
# PZ_DIR = the game folder: the one with ProjectZomboid64.json (a Linux dedicated server keeps the jar in java/ below it). Files come from this script's own
# folder (the Workshop download) or, in the repository, Contents/mods/ZomboidFixesB42/42.23/java/ (java/build.sh).
# Steam's Verify integrity and game updates rewrite ProjectZomboid64.json: run install again after them.
# Windows: use install.ps1 instead (it also sets up the server start files and the launch option the game needs there).
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
src="$here"; [[ -f "$src/zfix-agent.jar" ]] || src="$here/../Contents/mods/ZomboidFixesB42/42.23/java" # shipped copy: files beside it
: "${PZ_DIR:?set PZ_DIR to the game folder}"
dst="$PZ_DIR/ZomboidFixesB42"
json="$PZ_DIR/ProjectZomboid64.json"
py=python3; command -v python3 >/dev/null || py="py -3"

# Ours goes right after PZ Optimization's agent, or first without it, and always before any other -javaagent.
edit_json() {
  $py - "$json" "$1" <<'PY'
import json, sys
p, mode = sys.argv[1], sys.argv[2]
ours, pzopt = "-javaagent:ZomboidFixesB42/zfix-agent.jar", "-javaagent:pzopt/agent/pzopt-agent.jar"
j = json.load(open(p)); v = [a for a in j.get("vmArgs", []) if a != ours]
if mode == "add":
    v.insert(v.index(pzopt) + 1 if pzopt in v else 0, ours)
j["vmArgs"] = v
json.dump(j, open(p, "w"), indent="\t")
print("launcher:", " ".join(a for a in v if a.startswith("-javaagent")) or "no agents")
PY
}

case "${1:-}" in
  install)
    [[ -f "$src/zfix-agent.jar" ]] || { echo "no $src/zfix-agent.jar: run java/build.sh first" >&2; exit 1; }
    mkdir -p "$dst"
    # Copy, then rename into place: a running game or server reads classes from the jar it opened, and a rename
    # leaves that file untouched (cp would rewrite it in place); the new jar is used from the next start.
    cp "$src/zfix-agent.jar" "$dst/.zfix-agent.jar.new" && mv -f "$dst/.zfix-agent.jar.new" "$dst/zfix-agent.jar"
    cp "$src/menu.lua" "$dst/"
    if [[ -f "$dst/java.ini" ]]; then
      # Keep the choices; add the lines of fixes that are new since that copy (a missing line means off).
      $py - "$src/java.ini" "$dst/java.ini" <<'PY'
import re, sys
src, dst = sys.argv[1], sys.argv[2]
have = {m.group(1) for l in open(dst) if (m := re.match(r"\s*([A-Za-z0-9_]+)\s*=", l))}
add, comment = [], []
for l in open(src).read().splitlines():
    if re.match(r"\s*#", l): comment.append(l); continue
    m = re.match(r"\s*([A-Za-z0-9_]+)\s*=", l)
    if m and m.group(1) not in have: add += [""] + comment + [l]
    comment = []
if add:
    open(dst, "a").write("\n".join(add) + "\n"); print("java.ini: added", sum(1 for x in add if "=" in x and not x.lstrip().startswith("#")), "new fix(es)")
PY
    else
      cp "$src/java.ini" "$dst/"
    fi
    edit_json add
    echo "installed into $dst" ;;
  uninstall)
    edit_json remove
    rm -rf "$dst"
    # The agent's list of running fixes: left behind it would keep the Lua versions of those fixes off.
    rm -f "$HOME/Zomboid/Lua/ZomboidFixesB42_java_status.txt"
    echo "removed $dst" ;;
  *) echo "usage: $0 install|uninstall" >&2; exit 2 ;;
esac
