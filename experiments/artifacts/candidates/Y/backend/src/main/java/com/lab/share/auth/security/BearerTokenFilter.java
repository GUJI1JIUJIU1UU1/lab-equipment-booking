package com.lab.share.auth.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.share.auth.dto.ErrorResponse;
import com.lab.share.auth.exception.ApiException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class BearerTokenFilter extends OncePerRequestFilter {
  private final TokenService tokens;
  private final ObjectMapper mapper;

  public BearerTokenFilter(TokenService tokens, ObjectMapper mapper) {
    this.tokens = tokens;
    this.mapper = mapper;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    String path = request.getServletPath();
    return "OPTIONS".equals(request.getMethod())
        || List.of("/login", "/register", "/captchaImage", "/lab/health").contains(path);
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    String header = req.getHeader("Authorization");
    if (header != null) {
      try {
        if (!header.regionMatches(true, 0, "Bearer ", 0, 7)) throw new ApiException(401, "认证格式错误");
        String token = header.substring(7).trim();
        if (token.isEmpty()) throw new ApiException(401, "令牌不能为空");
        var user = tokens.authenticate(token);
        var authority = new SimpleGrantedAuthority("ROLE_" + user.role().toUpperCase(Locale.ROOT));
        var auth = new UsernamePasswordAuthenticationToken(user, null, List.of(authority));
        SecurityContextHolder.getContext().setAuthentication(auth);
      } catch (ApiException ex) {
        SecurityContextHolder.clearContext();
        res.setStatus(ex.getCode());
        res.setContentType("application/json;charset=UTF-8");
        mapper.writeValue(
            res.getOutputStream(),
            new ErrorResponse(ex.getCode(), ex.getMessage(), ex.getBizCode()));
        return;
      }
    }
    chain.doFilter(req, res);
  }
}
