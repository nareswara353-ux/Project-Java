package com.example.enterprise.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.ShallowEtagHeaderFilter;

@Configuration
public class HttpCachingConfig {

    @Bean
    public FilterRegistrationBean<ShallowEtagHeaderFilter> shallowEtagHeaderFilter() {
        FilterRegistrationBean<ShallowEtagHeaderFilter> registration =
                new FilterRegistrationBean<>(new ShallowEtagHeaderFilter());
        registration.setName("shallowEtagHeaderFilter");
        registration.addUrlPatterns(
                "/api/products/*",
                "/api/v1/products/*",
                "/api/audit-logs/*",
                "/api/v1/audit-logs/*"
        );
        registration.setOrder(10);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<CacheControlFilter> cacheControlFilter() {
        FilterRegistrationBean<CacheControlFilter> registration =
                new FilterRegistrationBean<>(new CacheControlFilter());
        registration.setName("cacheControlFilter");
        registration.addUrlPatterns("/*");
        registration.setOrder(5);
        return registration;
    }
}
