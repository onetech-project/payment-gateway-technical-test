package id.co.manjo.paymentgateway.config;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;

/**
 * Fails the application fast if it is started outside dev/test with the in-repo default
 * client secret (or a blank one). The default is committed to the repo, so anyone could
 * forge SNAP signatures against a real deployment that forgot to set {@code MANJO_CLIENT_SECRET}.
 */
@Component
public class SecretStartupValidator implements ApplicationListener<ApplicationReadyEvent> {

    private static final Set<String> NON_PROD_PROFILES = Set.of("dev", "test", "local");

    private final ManjoProperties properties;
    private final Environment environment;

    public SecretStartupValidator(ManjoProperties properties, Environment environment) {
        this.properties = properties;
        this.environment = environment;
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        String secret = properties.getSecurity().getClientSecret();
        String[] activeProfiles = environment.getActiveProfiles();

        // Local dev and the test suite run with no explicit profile — leave them alone.
        // Only enforce once an explicit, non-dev/test profile (e.g. "prod") is selected.
        boolean isProdLike = activeProfiles.length > 0
                && Arrays.stream(activeProfiles)
                        .map(String::toLowerCase)
                        .noneMatch(NON_PROD_PROFILES::contains);

        if (!isProdLike) {
            return;
        }
        if (secret == null || secret.isBlank()
                || ManjoProperties.DEFAULT_CLIENT_SECRET.equals(secret)) {
            throw new IllegalStateException(
                    "Refusing to start: MANJO_CLIENT_SECRET is unset or still the in-repo default. "
                            + "Set a strong, unique secret for non-dev/test deployments.");
        }
    }
}
