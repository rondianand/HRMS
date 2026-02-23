package com.thrikaal.SecurityConfig;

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