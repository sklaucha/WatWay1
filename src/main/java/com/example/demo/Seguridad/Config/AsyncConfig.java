package com.example.demo.Seguridad.Config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

// Habilita @Async: los mails (SmtpEmailService) se mandan en segundo plano

@Configuration
@EnableAsync
public class AsyncConfig {
}
