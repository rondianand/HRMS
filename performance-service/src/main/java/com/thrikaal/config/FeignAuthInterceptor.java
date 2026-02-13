package com.thrikaal.config;

import org.springframework.stereotype.Component;

import org.springframework.web.context.request.RequestContextHolder;

import org.springframework.web.context.request.ServletRequestAttributes;

import feign.RequestInterceptor;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 
 * Feign interceptor responsible for propagating authentication and user-context
 * 
 * headers to downstream services.
 *
 * 
 * 
 * Ensures that user identity and authorization data are preserved across
 * 
 * microservice calls.
 * 
 */

@Component

public class FeignAuthInterceptor implements RequestInterceptor {

	/**
	 * 
	 * Intercepts outgoing Feign requests and copies required headers from the
	 * 
	 * current HTTP request.
	 *
	 * 
	 * 
	 * @param template Feign request template
	 * 
	 */

	@Override

	public void apply(feign.RequestTemplate template) {

		ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

		// No active HTTP request (e.g., async or scheduled job)

		if (attrs == null)

			return;

		HttpServletRequest request = attrs.getRequest();

		// User context headers

		copyHeader(request, template, "email");

		copyHeader(request, template, "roles");

		copyHeader(request, template, "employeeId");

		copyHeader(request, template, "department");

		// Authorization token propagation

		copyHeader(request, template, "Authorization");

	}

	/**
	 * 
	 * Copies a single HTTP header from the incoming request to the outgoing Feign
	 * 
	 * request if present.
	 *
	 * 
	 * 
	 * @param request  incoming HTTP request
	 * 
	 * @param template outgoing Feign request template
	 * 
	 * @param header   header name to copy
	 * 
	 */

	private void copyHeader(HttpServletRequest request, feign.RequestTemplate template, String header) {

		String value = request.getHeader(header);

		if (value != null) {

			template.header(header, value);

		}

	}

}
