#!/system/bin/sh
# Выполняется при установке модуля через Magisk Manager / KernelSU Manager / APatch
ui_print "- Устанавливаю бинарники NetGuard (arp_tool)"
set_perm_recursive "$MODPATH/system/bin" 0 0 0755 0755
