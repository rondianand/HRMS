package com.thrikaal.SecurityConfig;



import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;

@Component
public class FeignAuthInterceptor implements RequestInterceptor {
 
    @Override
    public void apply(feign.RequestTemplate template) {
        // Get current request attributes (request context)
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        
        // If request attributes are null, return (no request context)
        if (attrs == null) return;

        // Fetch the current HttpServletRequest
        HttpServletRequest request = attrs.getRequest();
        
        // Forward relevant headers from the incoming request to Feign request
        copyHeader(request, template, "email");
        copyHeader(request, template, "roles");
        copyHeader(request, template, "employeeId");
        copyHeader(request, template, "department");
        
        // Also, propagate the Authorization token (Bearer token) for authentication
        copyHeader(request, template, "Authorization");
    }
    
    /**
     * Helper method to copy headers from incoming HTTP request to the Feign request
     */
    private void copyHeader(HttpServletRequest request, feign.RequestTemplate template, String header) {
        // Get the header value from the request
        String value = request.getHeader(header);
        
        // If header exists, add it to the Feign request
        if (value != null) {
            template.header(header, value);
        }
    }
}

