package com.unla.epicentrogourmet.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import com.unla.epicentrogourmet.helpers.ViewRouteHelper;
import com.unla.epicentrogourmet.services.implementation.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.util.function.Supplier;

/**
 * Seguridad: cada rol accede solo a su zona (/admin, /responsable, /empleado).
 * Las paginas publicas son el inicio, el login y el registro de unidades.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfiguration {

	private final UserService userService;

	public SecurityConfiguration(UserService userService) {
		this.userService = userService;
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		return http
				.csrf(csrf -> csrf
						.csrfTokenRepository(csrfTokenRepository())
						.csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler()))
				.addFilterAfter(new CsrfCookieFilter(csrfTokenRepository()), CsrfFilter.class)
				.authorizeHttpRequests(auth -> {
					auth.requestMatchers("/css/**", "/js/**", "/imgs/**", "/vendor/**").permitAll();
					auth.requestMatchers("/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**").permitAll();
					auth.requestMatchers("/", "/index", "/login", "/registro/**", "/error/**").permitAll();
					auth.requestMatchers("/admin/**").hasRole("ADMIN");
					auth.requestMatchers("/responsable/**").hasRole("RESPONSABLE");
					auth.requestMatchers("/empleado/**").hasRole("EMPLEADO");
					auth.anyRequest().authenticated();
				})
				.exceptionHandling(exceptions -> exceptions.defaultAuthenticationEntryPointFor(
						new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), new AntPathRequestMatcher("/api/**"))
					.defaultAuthenticationEntryPointFor(
						new LoginUrlAuthenticationEntryPoint(ViewRouteHelper.LOGIN_URL),
						new NegatedRequestMatcher(new AntPathRequestMatcher("/api/**"))))
				.formLogin(login -> {
					login.loginPage(ViewRouteHelper.LOGIN_URL);
					login.loginProcessingUrl("/loginprocess");
					login.usernameParameter("username");
					login.passwordParameter("password");
					login.defaultSuccessUrl("/loginsuccess", true);
					login.failureUrl("/login?error=true");
					login.permitAll();
				})
				.logout(logout -> {
					logout.logoutUrl("/logout");
					logout.logoutSuccessUrl("/login?logout=true");
					logout.permitAll();
				})
				.build();
	}

	@Bean
	CsrfTokenRepository csrfTokenRepository() {
		return CookieCsrfTokenRepository.withHttpOnlyFalse();
	}

	/** Emite el token legible por Swagger en respuestas que superan la validacion CSRF. */
	static final class CsrfCookieFilter extends OncePerRequestFilter {
		private final CsrfTokenRepository csrfTokenRepository;

		CsrfCookieFilter(CsrfTokenRepository csrfTokenRepository) {
			this.csrfTokenRepository = csrfTokenRepository;
		}

		@Override
		protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
				throws ServletException, IOException {
			boolean cookieAlreadyAdded = response.getHeaders("Set-Cookie").stream()
					.anyMatch(cookie -> cookie.startsWith("XSRF-TOKEN="));
			if ("GET".equals(request.getMethod()) && !cookieAlreadyAdded
					&& csrfTokenRepository.loadToken(request) == null) {
				CsrfToken token = csrfTokenRepository.generateToken(request);
				csrfTokenRepository.saveToken(token, request, response);
			}
			chain.doFilter(request, response);
		}
	}

	/** Acepta el token simple del cookie XSRF-TOKEN en el header que usa Swagger UI. */
	static final class SpaCsrfTokenRequestHandler implements CsrfTokenRequestHandler {
		private final CsrfTokenRequestHandler xorHandler = new XorCsrfTokenRequestAttributeHandler();
		private final CsrfTokenRequestHandler plainHandler = new CsrfTokenRequestAttributeHandler();

		@Override
		public void handle(HttpServletRequest request, HttpServletResponse response,
				Supplier<CsrfToken> csrfToken) {
			xorHandler.handle(request, response, csrfToken);
			// Materializa el token diferido para que CookieCsrfTokenRepository lo envíe al navegador.
			csrfToken.get();
		}

		@Override
		public String resolveCsrfTokenValue(HttpServletRequest request, CsrfToken csrfToken) {
			String headerValue = request.getHeader(csrfToken.getHeaderName());
			return StringUtils.hasText(headerValue)
					? plainHandler.resolveCsrfTokenValue(request, csrfToken)
					: xorHandler.resolveCsrfTokenValue(request, csrfToken);
		}
	}

	@Bean
	AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration)
			throws Exception {
		return authenticationConfiguration.getAuthenticationManager();
	}

	@Bean
	AuthenticationProvider authenticationProvider() {
		DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
		provider.setPasswordEncoder(passwordEncoder());
		provider.setUserDetailsService(userService);
		return provider;
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
