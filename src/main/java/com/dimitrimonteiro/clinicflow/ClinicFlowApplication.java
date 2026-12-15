package com.dimitrimonteiro.clinicflow;

import com.dimitrimonteiro.clinicflow.config.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

// No UserDetailsService: authentication is JWT-based (see ADR-0002), so the
// auto-configured in-memory user with a generated password must not exist.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableConfigurationProperties(JwtProperties.class)
public class ClinicFlowApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClinicFlowApplication.class, args);
    }
}
