package io.coderf.arklab.demo.module

import android.app.Application
import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.coderf.arklab.base.api.AppPropertiesConfig
import io.coderf.arklab.core.db.database.AttachmentDatabase
import io.coderf.arklab.core.db.repository.AttachmentRepositoryImpl
import io.coderf.arklab.demo.database.LocalChatDatabase
import io.coderf.arklab.demo.database.PersonDatabase
import io.coderf.arklab.demo.repository.LocalChatPagingRepositoryImpl
import io.coderf.arklab.demo.repository.RoomPagingRepositoryImpl
import io.coderf.arklab.speak.db.VoiceDatabase
import io.coderf.arklab.speak.db.VoiceMessageRepository
import io.coderf.arklab.speak.file.DefaultVoiceFileStore
import javax.inject.Singleton

/**
 * Demo 本地库与仓库提供：把 Application Context 留在 data 层，ViewModel 只注入仓库。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/23 10:27
 */
@Module
@InstallIn(SingletonComponent::class)
object DemoDatabaseModule {

    /** 人员分页仓库（含附件库）。 */
    @Provides
    @Singleton
    fun provideRoomPagingRepository(
        @ApplicationContext context: Context,
        appPropertiesConfig: AppPropertiesConfig,
    ): RoomPagingRepositoryImpl {
        val attachmentDao = AttachmentDatabase.getInstance(
            context,
            appPropertiesConfig.attachmentDataBase
        ).attachmentDao
        return RoomPagingRepositoryImpl(
            PersonDatabase.getInstance(context).personDao,
            AttachmentRepositoryImpl(attachmentDao)
        )
    }

    /** 本地聊天分页仓库。 */
    @Provides
    @Singleton
    fun provideLocalChatPagingRepository(
        @ApplicationContext context: Context,
    ): LocalChatPagingRepositoryImpl {
        return LocalChatPagingRepositoryImpl(
            LocalChatDatabase.getInstance(context).localChatMessageDao
        )
    }

    /** 语音消息仓库。 */
    @Provides
    @Singleton
    fun provideVoiceMessageRepository(
        application: Application,
    ): VoiceMessageRepository {
        return VoiceMessageRepository(
            VoiceDatabase.getInstance(application).voiceMessageDao(),
            DefaultVoiceFileStore(application)
        )
    }
}
