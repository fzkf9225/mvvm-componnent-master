# ============================================================================
# core-mqtt 模块自身混淆规则
#
# 仅在本模块 minifyEnabled = true 时生效（当前 build.gradle 为 false）。
# 宿主 App 开启 R8 时真正起作用的是 consumer-rules.pro，两份文件中
# 关于 io.coderf.arklab.mqtt.* 与 Paho 的保留范围必须保持一致。
# ============================================================================

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Exceptions,Signature,InnerClasses,EnclosingMethod
-keepattributes *Annotation*

-include consumer-rules.pro
