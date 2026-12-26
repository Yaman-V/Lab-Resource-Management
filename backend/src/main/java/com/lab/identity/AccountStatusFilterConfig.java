package com.lab.identity;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.security.SecurityProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registered here rather than as a @Component so other slices' @WebMvcTest contexts don't pick it up. */
@Configuration
class AccountStatusFilterConfig {

    @Bean
    FilterRegistrationBean<AccountStatusFilter> accountStatusFilter(UserRepository users, ObjectMapper objectMapper) {
        FilterRegistrationBean<AccountStatusFilter> registration =
                new FilterRegistrationBean<>(new AccountStatusFilter(users, objectMapper));
        registration.setOrder(SecurityProperties.DEFAULT_FILTER_ORDER + 1);
        return registration;
    }
}
