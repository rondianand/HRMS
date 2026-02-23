package com.thrikaal.SecurityConfig;

<<<<<<< HEAD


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

=======
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Feign interceptor used to propagate authentication and user context headers
 * to downstream microservices.
 *
 * This ensures that internal service-to-service calls carry the same security
 * and identity information as the original incoming request.
 */
@Component
public class FeignAuthInterceptor implements RequestInterceptor {

	/**
	 * Intercepts every Feign request before it is sent and copies relevant headers
	 * from the current HTTP request.
	 */
	@Override
	public void apply(feign.RequestTemplate template) {

		/** Retrieve the current request attributes from the thread-bound context */
		ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

		if (attrs == null)
			return;

		HttpServletRequest request = attrs.getRequest();

		copyHeader(request, template, "email");
		copyHeader(request, template, "roles");
		copyHeader(request, template, "employeeId");
		copyHeader(request, template, "department");
		copyHeader(request, template, "Authorization");
	}

	/**
	 * Copies a specific header from the incoming HTTP request to the outgoing Feign
	 * request, if present.
	 *
	 * @param request  incoming HTTP request
	 * @param template outgoing Feign request template
	 * @param header   header name to propagate
	 */
	private void copyHeader(HttpServletRequest request, feign.RequestTemplate template, String header) {
		String value = request.getHeader(header);

		if (value != null) {
			template.header(header, value);
		}
	}
}
>>>>>>> main
