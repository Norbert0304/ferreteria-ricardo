package com.gruporicardo.ferreteriaricardo.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ConfiguracionWeb implements WebMvcConfigurer {
    private final AutenticacionInterceptor autenticacionInterceptor;

    public ConfiguracionWeb(AutenticacionInterceptor autenticacionInterceptor) {
        this.autenticacionInterceptor = autenticacionInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(autenticacionInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/", "/login", "/registro", "/css/**", "/js/**", "/img/**", "/webjars/**", "/error");
    }
}
