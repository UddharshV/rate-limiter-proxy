package com.uddharsh.ratelimiterproxy.filter;

import com.uddharsh.ratelimiterproxy.ratelimiter.RateLimiter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.PrintWriter;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class RateLimitingFilterTest {

    //Missing X-Client-Id -> 400, chain not called
    //X-Client-Id and allowed by limiter -> chain called, no status set by filter
    //X-Client-ID present and limiter blocks

    /*
    Arrange:
    Mock 4 things: HttpServletRequest, HttpServletResponse, FilterChain and RateLimiter
    HttpServletResponse.getWriter() returns a PrintWriter -> This needs to be mocked too and whatever is written to it needs to be captured as well
     */

    @Test
    void missingClientIdShouldReturn400AndNotCallChain() throws IOException, ServletException{
        //Arrange
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        RateLimiter rateLimiter = mock(RateLimiter.class);
        PrintWriter writer = mock(PrintWriter.class);

        when(request.getHeader("X-Client-Id")).thenReturn(null);
        when(response.getWriter()).thenReturn(writer);

        RateLimitingFilter filter = new RateLimitingFilter(rateLimiter);
        //Act
        filter.doFilter(request, response, chain);

        //Assert
        verify(response).setStatus(400);
        verify(chain, never()).doFilter(any(), any());
    }
    @Test
    void xClientIdPresentLimiterAllows() throws IOException, ServletException{
        // Arrange
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        RateLimiter rateLimiter = mock(RateLimiter.class);

        when(request.getHeader("X-Client-Id")).thenReturn("client-01");
        when(rateLimiter.isAllowed("client-01")).thenReturn(true);

        RateLimitingFilter filter = new RateLimitingFilter(rateLimiter);

        // Act
        filter.doFilter(request, response, chain);

        // Assert
        verify(chain).doFilter(request,response);
    }
    @Test
    void xClientIdPresentLimiterBlocks() throws IOException, ServletException{
        // Arrange
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        RateLimiter rateLimiter = mock(RateLimiter.class);
        PrintWriter writer = mock(PrintWriter.class);

        when(request.getHeader("X-Client-Id")).thenReturn("client-01");
        when(rateLimiter.isAllowed("client-01")).thenReturn(false);
        when(response.getWriter()).thenReturn(writer);

        RateLimitingFilter filter = new RateLimitingFilter(rateLimiter);

        // Act
        filter.doFilter(request, response, chain);

        // Assert
        verify(response).setStatus(429);
        verify(chain, never()).doFilter(any(), any());
    }

}
