#!/usr/bin/env bash
# Loads every patched class through PZ Optimization's agent and ours together, as the game launches them (its agent
# first), in a scratch copy under java/build: nothing in the game folder or the Zomboid folder is touched. Run after
# java/build.sh, for every new PZ Optimization release before installing it: a release can load our classes before our
# agent starts (4.3.6) or recompile a method we patch (4.3.5), and the offline zfix.Check sees neither.
#   java/check-pzopt.sh [classes zip of a release | folder that holds pzopt/]     default: the installed game's pzopt
# Exit 1 on any patch that is NOT SEEN or skipped, but for ServerProfile's Lua timer (PZ Optimization's Event.trigger
# calls handlers its own way). ours-first.txt is the wrong order, for reading only: there PZ Optimization's transformer
# throws our patches of its classes away while our log says "on" (why zfix.rt.HostAgent puts ours behind its agent).
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
[[ -f "$here/../local/env.sh" ]] && source "$here/../local/env.sh"
: "${PZ_DIR:?set PZ_DIR to the game folder}"
win() { if command -v cygpath >/dev/null; then cygpath -w "$1"; else echo "$1"; fi; }
sep=":"; command -v cygpath >/dev/null && sep=";"
src=${1:-$PZ_DIR}
agent="$here/../Contents/mods/ZomboidFixesB42/42.23/java"
stage="$here/build/pzopt-check"
java=java; [[ -x "$PZ_DIR/jre64/bin/java" ]] && java="$PZ_DIR/jre64/bin/java"

rm -rf "$stage"; mkdir -p "$stage/game/ZomboidFixesB42" "$stage/home/Zomboid/Lua"
cd "$stage/game"
if [[ -f "$src" ]]; then jar xf "$(win "$src")" pzopt; else cp -r "$src/pzopt" .; fi
grep -E '^(commit|revision)=' pzopt/build-info.properties | tr '\n' ' '; echo
cp "$PZ_DIR/projectzomboid.jar" .
cp "$agent/zfix-agent.jar" ZomboidFixesB42/
sed '/^Verify=/!s/=false/=true/' "$agent/java.ini" > ZomboidFixesB42/java.ini # the fixes shipped off too

load() { # <name> <-javaagent arguments in their order>: every patch's state into <name>.txt
   local name=$1; shift
   rm -f ZomboidFixesB42/agent.log
   "$java" "$@" "-Duser.home=$(win "$stage/home")" -cp ".${sep}projectzomboid.jar" zfix.Check --load \
      "-cachedir=$(win "$stage/home/Zomboid")" > "$stage/$name.out" 2>&1 || true
   "$java" -cp "ZomboidFixesB42/zfix-agent.jar${sep}projectzomboid.jar" zfix.Check --log ZomboidFixesB42/agent.log > "$stage/$name.txt" || true
}
load ours-first -javaagent:ZomboidFixesB42/zfix-agent.jar -javaagent:pzopt/agent/pzopt-agent.jar
load pzopt-first -javaagent:pzopt/agent/pzopt-agent.jar -javaagent:ZomboidFixesB42/zfix-agent.jar

echo "on $(grep -c '^on ' "$stage/pzopt-first.txt" || true)"
grep -v '^on ' "$stage/pzopt-first.txt" || true
if grep -E '^(NOT SEEN|SKIPPED)' "$stage/pzopt-first.txt" | grep -v 'ServerProfile (zombie/Lua/Event.trigger)' >/dev/null; then
   echo "FAIL: patches not seen or skipped with this PZ Optimization"; exit 1
fi
echo "ok with this PZ Optimization"
