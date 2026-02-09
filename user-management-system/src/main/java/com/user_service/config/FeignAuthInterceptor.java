//package com.user_service.config;
//
//import feign.RequestInterceptor;
//import jakarta.servlet.http.HttpServletRequest;
//import org.springframework.stereotype.Component;
//import org.springframework.web.context.request.RequestContextHolder;
//import org.springframework.web.context.request.ServletRequestAttributes;
//
//@Component
//public class FeignAuthInterceptor implements RequestInterceptor {
//
//    @Override
//    public void apply(feign.RequestTemplate template) {
//
//        ServletRequestAttributes attrs =
//                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
//
//        if (attrs == null) return;
//
//        HttpServletRequest request = attrs.getRequest();
//
//        // Forward SAME headers received from API Gateway
//        copyHeader(request, template, "email");
//        copyHeader(request, template, "roles");
//        copyHeader(request, template, "employeeId");
//        copyHeader(request, template, "department");
//    }
//
//    private void copyHeader(
//            HttpServletRequest request,
//            feign.RequestTemplate template,
//            String header
//    ) {
//        String value = request.getHeader(header);
//        if (value != null) {
//            template.header(header, value);
//        }
//    }
//}
