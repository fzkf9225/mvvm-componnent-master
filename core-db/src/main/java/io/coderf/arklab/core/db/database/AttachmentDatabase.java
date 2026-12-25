package io.coderf.arklab.core.db.database;

import android.content.Context;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import io.coderf.arklab.common.bean.AttachmentBean;
import io.coderf.arklab.core.db.converter.RoomEnumConverters;
import io.coderf.arklab.core.db.converter.RoomJavaTimeConverters;
import io.coderf.arklab.core.db.converter.RoomJsonConverters;
import io.coderf.arklab.core.db.converter.RoomScalarConverters;
import io.coderf.arklab.core.db.dao.AttachmentDao;
import io.coderf.arklab.core.db.RoomLog;

/**
 * AttachmentDatabase 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2024/11/6 10:44
 * @updated 2026/11/9 版本 4：新增 liveInfo 实况扩展字段
 */
@Database(entities = {AttachmentBean.class}, version = 4, exportSchema = false)
@TypeConverters({RoomJsonConverters.class, RoomEnumConverters.class,
        RoomJavaTimeConverters.class, RoomScalarConverters.class})
public abstract class AttachmentDatabase extends RoomDatabase {
    // 规定格式的写法，(写成别的，根据room的版本的不同，可能有运行异常)
    // Java编码规范中的约定
    public abstract AttachmentDao getAttachmentDao();

    protected static volatile AttachmentDatabase attachmentDatabase;

    // 定义从版本1到版本2的迁移策略
    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            // 列不存在时才 ADD（shouldAddColumn = 列尚不存在）
            if (shouldAddColumn(database, "AttachmentBean", "thumbnailPath")) {
                database.execSQL("ALTER TABLE AttachmentBean ADD COLUMN thumbnailPath TEXT");
            }
            if (shouldAddColumn(database, "AttachmentBean", "pitch")) {
                database.execSQL("ALTER TABLE AttachmentBean ADD COLUMN pitch REAL");
            }
            if (shouldAddColumn(database, "AttachmentBean", "yaw")) {
                database.execSQL("ALTER TABLE AttachmentBean ADD COLUMN yaw REAL");
            }
            if (shouldAddColumn(database, "AttachmentBean", "roll")) {
                database.execSQL("ALTER TABLE AttachmentBean ADD COLUMN roll REAL");
            }
            if (shouldAddColumn(database, "AttachmentBean", "longitude")) {
                database.execSQL("ALTER TABLE AttachmentBean ADD COLUMN longitude REAL");
            }
            if (shouldAddColumn(database, "AttachmentBean", "latitude")) {
                database.execSQL("ALTER TABLE AttachmentBean ADD COLUMN latitude REAL");
            }
            if (shouldAddColumn(database, "AttachmentBean", "height")) {
                database.execSQL("ALTER TABLE AttachmentBean ADD COLUMN height REAL");
            }
        }
    };

    /**
     * 版本 2 → 3：移除反向业务关联字段 mainId、fieldName。
     * SQLite 通过重建表删除列。
     */
    public static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `AttachmentBean_new` (" +
                            "`mobileId` TEXT NOT NULL, " +
                            "`fileId` TEXT, " +
                            "`path` TEXT, " +
                            "`relativePath` TEXT, " +
                            "`thumbnailPath` TEXT, " +
                            "`fileName` TEXT, " +
                            "`fileSize` TEXT, " +
                            "`fileType` TEXT, " +
                            "`createTime` INTEGER NOT NULL, " +
                            "`createUser` TEXT, " +
                            "`otherInfo` TEXT, " +
                            "`pitch` REAL, " +
                            "`yaw` REAL, " +
                            "`roll` REAL, " +
                            "`longitude` REAL, " +
                            "`latitude` REAL, " +
                            "`height` REAL, " +
                            "PRIMARY KEY(`mobileId`)" +
                            ")"
            );
            database.execSQL(
                    "INSERT INTO `AttachmentBean_new` (" +
                            "`mobileId`, `fileId`, `path`, `relativePath`, `thumbnailPath`, " +
                            "`fileName`, `fileSize`, `fileType`, `createTime`, `createUser`, " +
                            "`otherInfo`, `pitch`, `yaw`, `roll`, `longitude`, `latitude`, `height`" +
                            ") SELECT " +
                            "`mobileId`, `fileId`, `path`, `relativePath`, `thumbnailPath`, " +
                            "`fileName`, `fileSize`, `fileType`, `createTime`, `createUser`, " +
                            "`otherInfo`, `pitch`, `yaw`, `roll`, `longitude`, `latitude`, `height` " +
                            "FROM `AttachmentBean`"
            );
            database.execSQL("DROP TABLE `AttachmentBean`");
            database.execSQL("ALTER TABLE `AttachmentBean_new` RENAME TO `AttachmentBean`");
        }
    };

    /**
     * 版本 3 → 4：新增实况图专用字段 liveInfo（与业务 otherInfo 分离）。
     */
    public static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            if (shouldAddColumn(database, "AttachmentBean", "liveInfo")) {
                database.execSQL("ALTER TABLE AttachmentBean ADD COLUMN liveInfo TEXT");
            }
        }
    };

    /**
     * 使用 PRAGMA table_info 判断列是否需要添加。
     *
     * @return true 表示列尚不存在，应执行 ADD COLUMN
     */
    private static boolean shouldAddColumn(@NonNull SupportSQLiteDatabase database,
                                           @NonNull String tableName,
                                           @NonNull String columnName) {
        try (android.database.Cursor cursor =
                     database.query("PRAGMA table_info(`" + tableName + "`)")) {
            int nameIndex = cursor.getColumnIndex("name");
            if (nameIndex < 0) {
                return true;
            }
            while (cursor.moveToNext()) {
                String name = cursor.getString(nameIndex);
                if (columnName.equalsIgnoreCase(name)) {
                    return false;
                }
            }
            return true;
        }
    }

    /// 写法和SQLiteOpenHelper一致，用单例模式
    // room默认不能在主线程中操作数据库，因为数据库是一个耗时操作
    // 实际项目中，默认使用异步
    public static synchronized AttachmentDatabase getInstance(Context context, String attachmentDatabaseName) {
        if (attachmentDatabase == null) {
            if (TextUtils.isEmpty(attachmentDatabaseName)) {
                attachmentDatabaseName = "io_coderf_arklab_attachment";
            }

            // 数据库的名字
            attachmentDatabase = RoomLog.attachTo(
                    Room.databaseBuilder(context.getApplicationContext(),
                                    AttachmentDatabase.class, attachmentDatabaseName)
                            // 添加迁移策略
                            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                            // 强制开启在主线程中操作数据库
                            .allowMainThreadQueries()
            ).build();
        }
        return attachmentDatabase;
    }
}
