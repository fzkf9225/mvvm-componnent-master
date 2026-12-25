package io.coderf.arklab.demo.module

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.coderf.arklab.base.gateway.MessageGateway
import io.coderf.arklab.demo.mqtt.MqttMessageGateway
import io.coderf.arklab.mqtt.MqttClient
import javax.inject.Singleton

/**
 * Demo 组装层：业务依赖 base.gateway.*；框架 media/mqtt 不感知 Gateway。
 * MediaGateway 见 [ActivityMediaGatewayModule] / [FragmentMediaGatewayModule]。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/9/1 22:51
 */
@Module
@InstallIn(SingletonComponent::class)
object MqttGatewayModule {

    @Provides
    @Singleton
    fun provideMqttClient(): MqttClient = MqttClient("AppMqtt")

    @Provides
    @Singleton
    fun provideMessageGateway(client: MqttClient): MessageGateway {
        return MqttMessageGateway(client) {
            null
        }
    }
}
