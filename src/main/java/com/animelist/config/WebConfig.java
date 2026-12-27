package com.animelist.config;

import com.animelist.security.HiddenRecordInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {
    private final HiddenRecordInterceptor hiddenRecords;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(hiddenRecords)
                .addPathPatterns("/anime/**", "/people/**", "/heroes/**");
    }
}
