package com.thrikaal.securityconfig;
import feign.RequestInterceptor;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration
public class FeignCookieForwardConfig {

    @Bean
    public RequestInterceptor cookieForwardInterceptor() {
        return template -> {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

            if (attrs == null) return;

            HttpServletRequest request = attrs.getRequest();

            // 1) Forward cookie ACCESS_TOKEN if present
            if (request.getCookies() != null) {
                for (Cookie c : request.getCookies()) {
                    if ("ACCESS_TOKEN".equals(c.getName())) {
                        template.header("Cookie", "ACCESS_TOKEN=" + c.getValue());
                        return;
                    }
                }
            }

            // 2) Fallback: forward Authorization header if present
            String auth = request.getHeader("Authorization");
            if (auth != null) {
                template.header("Authorization", auth);
            }
        };
    }
}
