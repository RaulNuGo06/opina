package com.opina.comun;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration(proxyBeanMethods = false)
public class WebConfig implements WebMvcConfigurer {

    private final LimitePeticiones limite;

    public WebConfig(LimitePeticiones limite) {
        this.limite = limite;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(limite)
                .addPathPatterns("/api/auth/**", "/api/negocios", "/api/negocios/*/opiniones");
    }
}
