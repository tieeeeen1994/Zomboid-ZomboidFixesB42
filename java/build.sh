#!/usr/bin/env bash
# Builds the Java part of Zomboid Fixes B42 and checks every patch against the installed game jar.
#   java/build.sh
# Needs a JDK 25 javac on PATH and PZ_DIR (the game folder); on this PC both come from the modding hub's
# D:\Zomboid\env.sh through the repo's gitignored local/env.sh, sourced here when it exists. Output: Contents/mods/ZomboidFixesB42/42.23/java/zfix-agent.jar + java.ini, the files the
# Workshop item carries (gitignored). The Build 42.22 add-on in 42.20/java is frozen and tracked (source: tag
# java-42.22); this script never writes there.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
out="$here/../Contents/mods/ZomboidFixesB42/42.23/java"
build="$here/build"
[[ -f "$here/../local/env.sh" ]] && source "$here/../local/env.sh"
command -v javac >/dev/null || { echo "javac not on PATH (a JDK 25)" >&2; exit 1; }
: "${PZ_DIR:?set PZ_DIR to the game folder}"
win() { if command -v cygpath >/dev/null; then cygpath -w "$1"; else echo "$1"; fi; }
sep=":"; command -v cygpath >/dev/null && sep=";"

rm -rf "$build"; mkdir -p "$build/classes" "$out"
find "$here/src" -name '*.java' | while read -r f; do win "$f"; done > "$build/sources.txt"
javac --release 25 -nowarn -cp "$(win "$PZ_DIR/projectzomboid.jar")" -d "$(win "$build/classes")" "@$(win "$build/sources.txt")"
printf 'Premain-Class: zfix.Agent\nCan-Retransform-Classes: true\n' > "$build/manifest.txt"
jar --create --file "$(win "$out/zfix-agent.jar")" --manifest "$(win "$build/manifest.txt")" -C "$(win "$build/classes")" .
cp "$here/java.ini" "$here/install.ps1" "$here/launch.cmd" "$here/menu.lua" "$out/"
# The in-game Workshop upload refuses .exe .dll .bat .app .dylib .sh .so .zip anywhere under Contents
# (42.22 SteamWorkshopItem.validateFileTypes, "FileTypeNotAllowed"), so the Linux installer ships as .bash.
rm -f "$out/install.sh"; cp "$here/install.sh" "$out/install.bash"
bad=$(find "$here/../Contents" -type f \( -name "*.exe" -o -name "*.dll" -o -name "*.bat" -o -name "*.app" -o -name "*.dylib" -o -name "*.sh" -o -name "*.so" -o -name "*.zip" \) ! -iname "*pyramid.zip")
[[ -z "$bad" ]] || { echo "the Workshop upload would refuse: $bad" >&2; exit 1; }

# the game folder on the class path too: PZ Optimization's own classes (pzopt/...) live there
java -cp "$(win "$out/zfix-agent.jar")$sep$(win "$PZ_DIR/projectzomboid.jar")$sep$(win "$PZ_DIR")" zfix.Check "$(win "$PZ_DIR/projectzomboid.jar")"
java -cp "$(win "$out/zfix-agent.jar")$sep$(win "$PZ_DIR/projectzomboid.jar")" zfix.rt.CraftItemIndex
java -cp "$(win "$out/zfix-agent.jar")" zfix.rt.HostAgent
# Every 42.23-or-later build in the modding hub (42.22 is frozen in 42.20/java): the sources must compile against it (a
# helper reading a field that build dropped would only fail in play) and every patch must match it or be marked fixed:.
for jar in ${PZ_HUB:+"$PZ_HUB"/42.2[3-9]*/projectzomboid.jar}; do
  [[ -f "$jar" ]] || continue
  echo "== $jar"
  rm -rf "$build/other"; mkdir -p "$build/other"
  javac --release 25 -nowarn -cp "$(win "$jar")" -d "$(win "$build/other")" "@$(win "$build/sources.txt")"
  java -cp "$(win "$out/zfix-agent.jar")$sep$(win "$jar")" zfix.Check "$(win "$jar")"
done
echo "built $out/zfix-agent.jar"
