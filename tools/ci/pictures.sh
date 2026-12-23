#!/bin/bash
# Photographs the opening scene and the drawings of the quests in the real game (CI only), with Paliers alone.
G="$HOME/game"
mkdir -p "$G/mods" "$G/resourcepacks/behemoon/assets"
cp build/libs/paliers-*.jar "$G/mods/"; rm -f "$G"/mods/*-sources.jar "$G"/mods/*-slim.jar
cp -r dist/quests/kubejs/assets/* "$G/resourcepacks/behemoon/assets/"
echo '{"pack":{"pack_format":15,"description":"test"}}' > "$G/resourcepacks/behemoon/pack.mcmeta"
printf 'resourcePacks:["vanilla","mod_resources","file/behemoon"]\nlang:fr_fr\nrenderDistance:6\nsimulationDistance:5\nguiScale:2\nonboardAccessibility:false\npauseOnLostFocus:false\ntutorialStep:none\nskipMultiplayerWarning:true\nnarrator:0\n' > "$G/options.txt"
timeout 900 xvfb-run -a -s "-screen 0 1280x720x24" env LIBGL_ALWAYS_SOFTWARE=1 \
  portablemc --main-dir "$HOME/mc" start forge::1.20.1-47.4.0 --mc-dir "$G" -u Alexandre --resolution 1280x720 \
  --jvm-arg=-Xmx3G --jvm-arg=-Dpaliers.pictures=true > game.log 2>&1 &
PID=$!
while kill -0 $PID 2>/dev/null; do
  sleep 5
  if grep -qE "Reported exception|This crash report has been saved|Mod loading has failed|\[Pictures\] finished" "$G/logs/latest.log" game.log 2>/dev/null; then
    sleep 12; pkill -f portablemc; pkill -f "java.*paliers.pictures"; break
  fi
done
mkdir -p /tmp/views
python3 - <<'P'
import glob, os
from PIL import Image
for f in sorted(glob.glob(os.path.expanduser("~/game/screenshots/*.png"))):
    Image.open(f).convert("RGB").save("/tmp/views/" + os.path.basename(f)[:-4] + ".jpg", quality=86)
P
grep -E "Pictures\]|Paliers\]|ERROR|Exception|Caused|at dev.behemoon" "$G/logs/latest.log" | head -300 > /tmp/views/journal.txt
