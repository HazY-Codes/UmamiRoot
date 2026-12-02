#!/system/bin/sh
# Classic ksud wrapper for v3.3.1-65+ (backslashxx) and upstream Classic builds
# that do not accept --ro-partitions / --soft-reboot from libexp.so.
REAL=/data/data/com.example.universalsystemporter/ksud-classic-real
[ -f "$REAL" ] || exit 1
/system/bin/cp -f "$REAL" /data/local/tmp/.ksud-stage || exit 1
/system/bin/chmod 755 /data/local/tmp/.ksud-stage || exit 1
/system/bin/mount -o bind /data/local/tmp/.ksud-stage /system/bin/atrace || exit 1
/system/bin/atrace late-load --package-name me.weishu.kernelsu &
exit 0
