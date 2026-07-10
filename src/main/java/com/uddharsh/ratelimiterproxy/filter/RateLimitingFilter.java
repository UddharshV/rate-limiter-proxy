package com.uddharsh.ratelimiterproxy.filter;

import com.uddharsh.ratelimiterproxy.ratelimiter.RateLimiter;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Profile("!upstream")
@Component
public class RateLimitingFilter implements Filter {

    private final RateLimiter rateLimiter; //We are calling RateLimiter's interface - so that RateLimitingFilter never needs to know or care whether it's talking to the in-memory implementation or the Redis Implementation

    public RateLimitingFilter(RateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain) throws IOException, ServletException {
        //ServletRequest / ServletResponse are generic -> Needs to be cast to their HTTP types for access to headers, status codes and writers through request and response
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        //Extracting X-Client-Id from the header
        String clientId = request.getHeader("X-Client-Id");

        //Check if clientId is null or empty: return 400 Bad Request if so
        if(clientId == null || clientId.isBlank()){
            response.setStatus(400);
            response.setContentType("text/plain");
            servletResponse.getWriter().write("Bad Request");
            return; //Stops from calling the filterChain.doFilter - so that the request never reaches the controller
        }
        //Call rateLimiter.isAllowed(clientId) - apply rate limiting:
        boolean allowed = rateLimiter.isAllowed(clientId);
        if(allowed) //consults in-memory sliding window to see if the client is below the set threshold
            filterChain.doFilter(request, response);
        else{
            response.setStatus(429);
            response.setContentType("text/plain");
            servletResponse.getWriter().write("Too Many Requests");
        }
    }
}
