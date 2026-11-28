package com.finance.interceptor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	@Autowired
	private FinInterceptor finInterceptor;

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(finInterceptor).addPathPatterns("/finova/api/v1/**", "/customer/**")
				.excludePathPatterns("/customer/login", "/customer/register", "/customer/validation",
						"/customer/logout", "/customer/session-expired");
	}
}