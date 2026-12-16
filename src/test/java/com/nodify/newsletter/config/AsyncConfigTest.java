package com.nodify.newsletter.config;

import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

class AsyncConfigTest {

    @Test
    void getAsyncExecutor_returnsConfiguredExecutor() {
        AsyncConfig config = new AsyncConfig();
        Executor executor = config.getAsyncExecutor();

        assertNotNull(executor);
        assertInstanceOf(ThreadPoolTaskExecutor.class, executor);
        ThreadPoolTaskExecutor tpe = (ThreadPoolTaskExecutor) executor;
        assertEquals(5, tpe.getCorePoolSize());
        assertEquals(10, tpe.getMaxPoolSize());
        assertEquals(100, tpe.getQueueCapacity());
    }
}