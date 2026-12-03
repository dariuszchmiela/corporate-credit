package pl.dchmiela.corporatecredit.vatregistry;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import org.aopalliance.intercept.MethodInvocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.resilience.retry.MethodRetryEvent;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;

@Component
public class VatRegistryRetryLogger {

    private static final Logger LOGGER = LoggerFactory.getLogger(VatRegistryRetryLogger.class);

    private final Map<MethodInvocation, Integer> attempts = Collections.synchronizedMap(new WeakHashMap<>());

    @EventListener
    public void onRetryEvent(MethodRetryEvent event) {
        if (event.getMethod().getDeclaringClass() != VatRegistryGateway.class) {
            return;
        }
        if (event.isRetryAborted()) {
            LOGGER.warn("VAT registry call given up after {} attempt(s)", attempts.remove(event.getSource()));
            return;
        }
        int attempt = attempts.merge(event.getSource(), 1, Integer::sum);
        LOGGER.warn("VAT registry call failed on attempt {}: {}", attempt, describe(event.getFailure()));
    }

    private String describe(Throwable failure) {
        if (failure instanceof RestClientResponseException responseException) {
            return "HTTP " + responseException.getStatusCode().value();
        }
        return failure.getClass().getSimpleName();
    }
}
