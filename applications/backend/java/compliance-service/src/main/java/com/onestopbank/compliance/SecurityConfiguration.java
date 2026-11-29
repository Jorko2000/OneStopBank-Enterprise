package com.onestopbank.compliance;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.SecurityFilterChain;
@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {
 @Bean SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
  return http.csrf(c -> c.disable()).authorizeHttpRequests(a -> a
    .requestMatchers("/actuator/health","/actuator/info").permitAll()
    .anyRequest().authenticated())
    .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter()))).build();
 }
 @Bean JwtAuthenticationConverter converter() {
  var c = new JwtAuthenticationConverter();
  c.setJwtGrantedAuthoritiesConverter((Jwt jwt) -> {
   var access=jwt.getClaim("realm_access");
   if (!(access instanceof java.util.Map<?,?> map) || !(map.get("roles") instanceof java.util.Collection<?> roles)) return java.util.List.of();
   return roles.stream().filter(String.class::isInstance).map(String.class::cast)
     .map(r -> new SimpleGrantedAuthority("ROLE_"+r)).toList();
  });
  return c;
 }
}
