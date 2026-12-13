#!/system/bin/sh
# Выполняется при каждом старте системы (late_start service) — на случай,
# если права на файлы слетели после OTA/обновления модуля.
MODDIR=${0%/*}
chmod 755 "$MODDIR"/system/bin/* 2>/dev/null
