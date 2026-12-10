package com.nightwatch.user;

import com.nightwatch.config.NightWatchProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "spring.cassandra.contact-points")
public class BootstrapAdminRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);

    private final UserService userService;
    private final NightWatchProperties properties;

    public BootstrapAdminRunner(UserService userService, NightWatchProperties properties) {
        this.userService = userService;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        userService.ensureBootstrapAdmin(
                properties.getBootstrap().getAdminEmail(),
                properties.getBootstrap().getAdminPassword()
        );
        log.info("Verified bootstrap admin user email={}", properties.getBootstrap().getAdminEmail());
    }
}
