package passkey;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@SpringBootApplication
public class PasskeyApplication extends SpringBootServletInitializer {
	private static final Logger log = LoggerFactory.getLogger(PasskeyApplication.class);

	public static void main(String[] args) {
		SpringApplication.run(PasskeyApplication.class, args);
	}

	@Override
	protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
		return application.sources(PasskeyApplication.class);
	}

	@Bean
	ApplicationRunner applicationRunner(Environment env) {
		return args -> {
			log.info(">>> Application started <<<");
			log.info("Active profiles: {}", (Object) env.getActiveProfiles());
			log.info("WebAuthn RP ID: {}", env.getProperty("webauthn.rp.id"));
		};
	}
}
