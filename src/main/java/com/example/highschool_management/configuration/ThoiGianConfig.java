package com.example.highschool_management.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class ThoiGianConfig {
    @Bean
    public Clock dongHoVietNam() {
        return Clock.system(ZoneId.of("Asia/Ho_Chi_Minh"));
    }
}
