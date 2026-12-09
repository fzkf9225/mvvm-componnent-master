package io.coderf.arklab.common.bean;

import androidx.annotation.NonNull;
import androidx.databinding.BaseObservable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.util.UUID;

import io.coderf.arklab.core.utils.StringUtil;

/**
 * BaseDaoBean 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2024/11/6 13:29
 */
@Entity(ignoredColumns = {"mCallbacks"})
public abstract class BaseDaoBean extends BaseObservable {

    // 用于标识表中的主键以及主键自增
    @PrimaryKey
    @NonNull
    private String id = StringUtil.getUUID();

    @NonNull
    public String getId() {
        return id;
    }

    public void setId(@NonNull String id) {
        this.id = id;
    }
}

