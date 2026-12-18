
package com.reloop.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.reloop.entity.Role;
import com.reloop.entity.User;
import com.reloop.entity.UserRole;
import com.reloop.repository.UserRepository;
import com.reloop.repository.UserRoleRepository;

import lombok.RequiredArgsConstructor;

@Configuration
@RequiredArgsConstructor
public class AdminInitializer {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;

@Bean
public CommandLineRunner createNetworkVerifier() {
    return args -> {

        String email = "verifier@reloop.com";

        if (userRepository.existsByEmail(email)) {
            return;
        }

        User verifier = new User();
        verifier.setName("Network Verifier");
        verifier.setEmail(email);
        verifier.setPasswordHash(
            passwordEncoder.encode("Verifier@12345")
        );

        userRepository.save(verifier);

        UserRole userRole = new UserRole();
        userRole.setUser(verifier);
        userRole.setRole(Role.NETWORK_VERIFIER);

        userRoleRepository.save(userRole);

        System.out.println("Network Verifier Created Successfully!");
    };
}


    @Bean
    public CommandLineRunner createAdmin() {
        return args -> {

            String adminEmail = "admin@reloop.com";

            if (userRepository.existsByEmail(adminEmail)) {
                return;
            }

            User admin = new User();
            admin.setName("ReLoop Admin");
            admin.setEmail(adminEmail);
            admin.setPasswordHash(
                passwordEncoder.encode("Admin@12345")
            );

            userRepository.save(admin);

            UserRole userRole = new UserRole();
            userRole.setUser(admin);
            userRole.setRole(Role.ADMIN);

            userRoleRepository.save(userRole);

            System.out.println("Default Admin Created Successfully!");
        };
    }
}
