#!/usr/bin/env bash
# Test this working copy on the dedicated server without a Workshop upload, or go back to the Workshop copy.
#   scripts/dev-server.sh install   copy Contents/mods/ZomboidFixesB42 (build the Java part first: java/build.sh) to the
#                                   server's ~/Zomboid/Workshop/ZomboidFixesB42/, and install its Java add-on
#   scripts/dev-server.sh remove    delete that copy and put the Workshop copy's Java add-on back
# Restart the server afterwards (it loads mods and the Java add-on at start).
#
# Why it works: a server in Steam mode lists mod folders as workshop,steam,mods (ZomboidFileSystem.getAllModFolders)
# and the first folder holding a mod id wins; "workshop" is every folder in <cachedir>/Workshop with Contents/mods in
# it (SteamWorkshop.getStageFolders), so this copy beats the subscribed download, as this folder does on the dev PC.
# While it differs from the Workshop copy, players who only have the Workshop copy fail the Lua check when joining.
#
# ZF_SERVER (user@host) and ZF_SERVER_GAME (the server's game folder) come from local/env.sh (gitignored);
# ZF_SERVER_FOLDER=42.20 there while the server still runs Build 42.22 (its frozen Java add-on), else 42.23.
set -euo pipefail
repo=$(cd "$(dirname "$0")/.." && pwd)
source "$repo/local/env.sh"
: "${ZF_SERVER:?set ZF_SERVER=user@host in local/env.sh}"
: "${ZF_SERVER_GAME:?set ZF_SERVER_GAME (the server game folder, e.g. /opt/pzserver) in local/env.sh}"
mod="$repo/Contents/mods/ZomboidFixesB42"
dev='~/Zomboid/Workshop/ZomboidFixesB42'
workshop_java="$ZF_SERVER_GAME/steamapps/workshop/content/108600/3800148259/mods/ZomboidFixesB42/${ZF_SERVER_FOLDER:-42.23}/java"

case "${1:-}" in
  install)
    [[ -f "$mod/${ZF_SERVER_FOLDER:-42.23}/java/zfix-agent.jar" ]] || { echo "no zfix-agent.jar: run java/build.sh first" >&2; exit 1; }
    # tar over ssh: the whole mod folder, replacing the old copy; LF line endings for the bash installer
    tar -C "$repo/Contents/mods" -cf - ZomboidFixesB42 | ssh -o BatchMode=yes "$ZF_SERVER" "set -e
      rm -rf $dev; mkdir -p $dev/Contents/mods; tar -xf - -C $dev/Contents/mods
      sed -i 's/\r\$//' $dev/Contents/mods/ZomboidFixesB42/${ZF_SERVER_FOLDER:-42.23}/java/install.bash
      PZ_DIR='$ZF_SERVER_GAME' bash $dev/Contents/mods/ZomboidFixesB42/${ZF_SERVER_FOLDER:-42.23}/java/install.bash install
      grep -o 'modversion=.*' $dev/Contents/mods/ZomboidFixesB42/${ZF_SERVER_FOLDER:-42.23}/mod.info"
    echo "dev copy on the server; restart it to load it" ;;
  remove)
    ssh -o BatchMode=yes "$ZF_SERVER" "set -e
      rm -rf $dev
      PZ_DIR='$ZF_SERVER_GAME' bash '$workshop_java/install.bash' install"
    echo "dev copy removed, Workshop copy's Java add-on back; restart the server" ;;
  *) echo "usage: $0 install|remove" >&2; exit 2 ;;
esac
