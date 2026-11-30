package note_api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/** JWT 리소스 서버 + CORS. /api/auth/** 는 로그인 전 허용. */
@Configuration
public class SecurityConfig {

    private final CorsProperties corsProperties;

    /** CORS 허용 origin 설정 주입. */
    public SecurityConfig(CorsProperties corsProperties) {
        this.corsProperties = corsProperties;
    }

    /** JWT 검증. 온보딩·소셜 complete만 인증 필요, 나머지 /api/auth는 permitAll. */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(request -> request
                // SNS 온보딩은 임시 JWT가 있어야 하는 인증 경로.
                .requestMatchers(
                        "/api/auth/onboarding-status",
                        "/api/auth/social/complete",
                        "/api/auth/withdraw").authenticated()
                .requestMatchers("/api/auth/**", "/error").permitAll()
                .requestMatchers("/api/**").authenticated()
                .anyRequest().permitAll());

        http.oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
        // 프론트가 JSON POST를 하므로 CSRF는 끈다. refresh는 SameSite cookie.
        http.csrf(csrf -> csrf.disable());
        http.cors(cors -> cors.configurationSource(corsConfigurationSource()));

        return http.build();
    }

    /** 프론트 origin만. credentials 허용(refresh cookie). */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(corsProperties.allowedOrigins());
        configuration.setAllowedMethods(java.util.List.of("GET", "POST", "OPTIONS"));
        configuration.setAllowedHeaders(java.util.List.of("*"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);

        return source;
    }
}
