package com.example.Dentmarc.config;

import com.example.Dentmarc.api.ApiSecurityErrorHandler;
import com.example.Dentmarc.api.JwtAuthenticationFilter;
import com.example.Dentmarc.service.AdminUserDetailsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

// El panel (/admin/**) solo lo ve un administrador con sesion activa; el resto de la tienda sigue publica.
// CSRF queda habilitado (por defecto), asi que los formularios deben usar th:action.
@Configuration
public class SeguridadConfig {

	@Autowired
	private AdminUserDetailsService adminUserDetailsService;

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration config = new CorsConfiguration();
		config.setAllowedOriginPatterns(List.of("*"));
		config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		config.setAllowedHeaders(List.of("*"));
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", config);
		return source;
	}

	@Bean
	@Order(1)
	public SecurityFilterChain apiFiltro(HttpSecurity http,
										 JwtAuthenticationFilter jwtAuthenticationFilter,
										 ApiSecurityErrorHandler apiSecurityErrorHandler) throws Exception {
		http.securityMatcher("/api/**")
				.cors(Customizer.withDefaults())
				.csrf(csrf -> csrf.disable())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.exceptionHandling(exceptions -> exceptions
						.authenticationEntryPoint(apiSecurityErrorHandler)
						.accessDeniedHandler(apiSecurityErrorHandler))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.POST, "/api/v1/tokens", "/api/v1/customers").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/products/**", "/api/v1/categories/**").permitAll()
						.anyRequest().hasRole("USUARIO"))
				.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
		return http.build();
	}

	@Bean
	@Order(2)
	public SecurityFilterChain filtro(HttpSecurity http) throws Exception {
		http.userDetailsService(adminUserDetailsService);

		http.authorizeHttpRequests(auth -> auth
				.requestMatchers("/admin/login").permitAll()
				.requestMatchers("/admin/**").hasRole("ADMINISTRADOR")
				.anyRequest().permitAll());

		http.formLogin(form -> form
				.loginPage("/admin/login")
				.loginProcessingUrl("/admin/login")
				.usernameParameter("username")
				.passwordParameter("password")
				.defaultSuccessUrl("/admin/resumen", true)
				.failureUrl("/admin/login?error")
				.permitAll());

		http.logout(logout -> logout
				.logoutUrl("/admin/logout")
				.invalidateHttpSession(true)
				.deleteCookies("JSESSIONID")
				.logoutSuccessUrl("/admin/login?logout"));

		return http.build();
	}

}