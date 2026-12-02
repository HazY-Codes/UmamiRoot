#!/system/bin/sh
# SukiSU-Nova ksud wrapper — ensures late-load runs with com.sukisu.nova
# regardless of which native DirtyFrag engine (.so) is loaded.
REAL=/data/data/com.example.universalsystemporter/ksud-sukisu-real
[ -f "$REAL" ] || exit 1
/system/bin/cp -f "$REAL" /data/local/tmp/.ksud-stage || exit 1
/system/bin/chmod 755 /data/local/tmp/.ksud-stage || exit 1
/system/bin/mount -o bind /data/local/tmp/.ksud-stage /system/bin/atrace || exit 1
/system/bin/atrace late-load --package-name com.sukisu.nova &
exit 0
