package com.hayan.ecommerseapp.config;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
// @Bean marks a method whose return value Spring should manage and make available
// for other classes to use (dependency injection) — like PasswordEncoder below

import org.springframework.context.annotation.Configuration;
// @Configuration marks this whole class as a source of bean definitions/setup,
// read by Spring automatically when the app starts

import org.springframework.security.authentication.AuthenticationManager;
//The authentication manager tells Whether my email + password is valid or not

import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
// A helper Spring already sets up internally — it knows how to correctly build the
// AuthenticationManager bean, we just use it to retrieve that ready-made object

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
// The object we use to actually define our security rules (which URLs are public, etc.)
//HTTP security allows configuring how HTTP requests should be secured.

import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
// The annotation that turns on Spring Security's customizable web protection
//It tells Spring, use Spring Security to protect my web or API requests.

import org.springframework.security.config.http.SessionCreationPolicy;
// Lets us set STATELESS mode — no server-side session memory (JWT handles identity instead)


import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
// The actual hashing algorithm implementation we'll use to encrypt passwords

import org.springframework.security.crypto.password.PasswordEncoder;
// The general interface for "something that can hash/verify passwords" —
// BCryptPasswordEncoder is the specific implementation of this

import org.springframework.security.web.SecurityFilterChain;
// The return type of our security rule-defining method — represents the full
// set of security rules Spring will apply to every incoming request
import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
@Configuration  //it contains the configuration Settings,it is read by spring when starting the application.
@EnableWebSecurity //enables the spring security
@EnableMethodSecurity //turns on @PreAuthorize checks across the app
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
// The filter we just built — needs to run on every request


    //Defines how passwords get hashed before storing Check during login.
    @Bean
         public PasswordEncoder passwordEncoder(){

        return new BCryptPasswordEncoder();
    }

   // basically We are setting a rule for our security in this object.
    @Bean//Telling Spring to handle this object for me
        public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // Not needed for token-based REST APIs
//
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/categories/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/products/**").permitAll()
                        .requestMatchers("/api/cart/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/reviews/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/payments/webhook").permitAll()
                        .anyRequest().authenticated()

                )

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build(); //create the Security chain from the above rules
    }

    @Bean
    //Basically tells Spring, authentication login credentials valid?
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception{
        return config.getAuthenticationManager();

    }

}


