package com.ghq.backend.config;

import com.ghq.backend.redis.RedisInboundMessageListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/**
 * Redis 监听配置。
 */
@Configuration
public class RedisListenerConfig {

    /**
     * 创建 Redis 监听容器。
     *
     * @param connectionFactory 连接工厂
     * @param listener          监听器
     * @param topicsProperties  topic 配置
     * @return 监听容器
     */
    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(RedisConnectionFactory connectionFactory,
                                                                       RedisInboundMessageListener listener,
                                                                       RedisTopicsProperties topicsProperties) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(listener, new ChannelTopic(topicsProperties.getUplink()));
        container.addMessageListener(listener, new ChannelTopic(topicsProperties.getStatusEvent()));
        return container;
    }
}
