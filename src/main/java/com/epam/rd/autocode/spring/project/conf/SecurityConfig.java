package com.epam.rd.autocode.spring.project.conf;

import com.epam.rd.autocode.spring.project.repo.ClientRepository;
import com.epam.rd.autocode.spring.project.repo.EmployeeRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig{
    // Place your code here
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception{
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/books", "/login", "/register", "/css/**", "/js/**", "/h2-console/**", "/error").permitAll()
                        .requestMatchers("/books/add", "/books/edit/**", "/books/delete/**", "/clients/**", "/employees/**").hasRole("EMPLOYEE")
                        .requestMatchers("/cart/**", "/orders/create").hasRole("CLIENT")
                        .requestMatchers("/employees/**").denyAll()
                        .anyRequest().authenticated()
                )
                .formLogin(form ->form
                        .loginPage("/login")
                        .usernameParameter("email")
                        .defaultSuccessUrl("/books",  true)
                        .permitAll()
                )
                .logout(logout ->logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/")
                        .permitAll()
                )
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"))
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));

        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService(ClientRepository clientRepository, EmployeeRepository employeeRepository) {
        return email -> {
            var employee = employeeRepository.findByEmail(email);
            var client =  clientRepository.findByEmail(email);
            if (employee.isPresent()) {
                return User.builder()
                        .username(employee.get().getEmail())
                        .password(employee.get().getPassword())
                        .roles("EMPLOYEE")
                        .build();
            }
            else if (client.isPresent()) {
                return User.builder()
                        .username(client.get().getEmail())
                        .password(client.get().getPassword())
                        .roles("CLIENT")
                        .build();
            }
            throw new UsernameNotFoundException("User not found" + email);
        };
    }
}
