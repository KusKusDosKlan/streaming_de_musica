package com.IEGP3.streamingApp.config;

import jakarta.servlet.http.*;
import org.slf4j.*;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
public class WebConfig implements WebMvcConfigurer {
  private static final Logger log = LoggerFactory.getLogger("catalog.audit");

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry
        .addInterceptor(
            new HandlerInterceptor() {
              @Override
              public void afterCompletion(
                  HttpServletRequest request,
                  HttpServletResponse response,
                  Object handler,
                  Exception exception) {
                String path = request.getRequestURI();
                if (request.getUserPrincipal() != null
                    && path.matches("/api/v1/admin/(artists|albums)(/[0-9]+)?"))
                  log.info(
                      "admin={} action={} resource={} status={}",
                      request.getUserPrincipal().getName(),
                      request.getMethod(),
                      response.getHeader("Location") == null
                          ? path
                          : response.getHeader("Location"),
                      response.getStatus());
              }
            })
        .addPathPatterns("/api/v1/admin/**");
  }
}
