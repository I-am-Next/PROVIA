package com.pm.bookingservicefeign.userservice;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class UserServiceFeignConfig {

    @Bean
    public RequestInterceptor internalServiceRequestInterceptor(
            @Value("${internal.service-key}") String internalServiceKey
    ) {
        return requestTemplate -> requestTemplate.header(
                "X-Internal-Service-Key",
                internalServiceKey
        );
    }
}