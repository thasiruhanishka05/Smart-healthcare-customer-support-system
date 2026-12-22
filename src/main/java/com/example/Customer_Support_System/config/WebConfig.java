package com.example.Customer_Support_System.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final StaffApprovalInterceptor staffApprovalInterceptor;

    public WebConfig(StaffApprovalInterceptor staffApprovalInterceptor) {
        this.staffApprovalInterceptor = staffApprovalInterceptor;
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(staffApprovalInterceptor).addPathPatterns("/api/**");
    }
}
