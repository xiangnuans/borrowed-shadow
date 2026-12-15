#!/system/bin/sh
# From a completed game, run a second round without recreating the app.
# adb -s emulator-PORT shell sh < tools/river/replay-check.sh
set -eu
app=com.xiangnuan.shadowtheatre
p=$(pidof "$app"|cut -d" " -f1)
test -n "$p" || { echo "Launch the game first" >&2; exit 2; }
case "$(logcat -d --pid="$p" -s Canal:I |grep "act="|tail -1)" in
  *"act=DONE "*) ;;
  *) echo "Complete the first round before replay" >&2; exit 2 ;;
esac
press(){
  test "$(pidof "$app" | cut -d" " -f1)" = "$p" || exit 2
  dumpsys window | grep mCurrentFocus | grep -Fq "$app/" || {
    echo "Game lost keyboard focus" >&2; exit 2
  }
  cmd input keyevent "$@" </dev/null >/dev/null
}
untilact(){
 for i in $(seq 1 85);do
  test -e "/proc/$p" || exit 2
  case "$(logcat -d -T "$mark" --pid="$p" -s Canal:I |grep "act="|tail -1)" in *"act=$1 "*)return;;esac
  sleep .4
 done
 exit 1
}
bloom(){
 for i in $(seq 1 120);do
  if [ "$(logcat -d -T "$mark" --pid="$p" -s ShadowTheatre:I |grep -c "cue=Lantern")" -ge "$1" ];then sleep 1;return;fi
  sleep .35
 done
 exit 1
}
mark=$(date "+%m-%d %H:%M:%S.%3N")
sleep .15
press 62
sleep 1
untilact TEASE
echo start=$(date +%s.%3N)
sleep 2
press 21 21 21 21
untilact STOLEN
sleep 2
press 22 22 22 20 20
untilact TEA
sleep 1
press 22 22 22 22 22 22 22
sleep .5
press 20 20 20
untilact BOAT
sleep 2
echo boat
sleep .25
press 21 21 21 21 21 21 51 51 51 51
bloom 1
press 22 22 22 22 22 22 47 47 47 47 47 47 47
bloom 2
sleep 2
echo bloom
press 22 22 22 22 22 22 51 51 51 51 51 51 51
untilact MOON
sleep 2
echo moon
press 19 19 19 19
sleep .7
press 19 19 19 19 19 19
untilact LURE
sleep 2
echo lure
press 20 20 20 20
sleep .23
press 19 19 19
sleep 1.1
press 21 21 21 21
press 20 20 20 62
bloom 4
press 19 19 19
sleep .42
press 19 19 19 19

untilact DONE
sleep 1
logcat -d -T "$mark" --pid="$p" -v epoch -s Canal:I ShadowTheatre:I |grep -E "act=|cue="
test "$(pidof "$app" | cut -d" " -f1)" = "$p"
echo "Replay completed, pid=$p"
