package com.fintrack.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Enables @Async, used to send emails without blocking the request. */
@Configuration
@EnableAsync
public class AsyncConfig {
}
