# core-db：Room Entity / DAO / Database / 请求配置
-keep class io.coderf.arklab.core.db.dao.** { *; }
-keep class io.coderf.arklab.core.db.database.** { *; }
-keep class io.coderf.arklab.core.db.converter.** { *; }
-keep class io.coderf.arklab.core.db.annotation.** { *; }
-keep class io.coderf.arklab.core.db.repository.** { *; }
-keep class io.coderf.arklab.core.db.** { *; }

# 从 core-base 迁入的 Room 请求配置（含 Builder 内部类）

# 业务侧继承的 Dao / Repository，避免 R8 裁掉抽象方法
-keep class * extends io.coderf.arklab.core.db.dao.BaseRoomDao { *; }

-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao class *
-keep @androidx.room.Database class *
-dontwarn androidx.room.paging.**
