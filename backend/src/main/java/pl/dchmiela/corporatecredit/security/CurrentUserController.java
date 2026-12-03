package pl.dchmiela.corporatecredit.security;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Current user")
@RequestMapping(CurrentUserController.PATH)
public class CurrentUserController {

    public static final String PATH = "/api/v1/me";
    private static final String ROLE_PREFIX = "ROLE_";

    private static final Logger LOGGER = LoggerFactory.getLogger(CurrentUserController.class);

    @Operation(summary = "Login and roles of the authenticated user")
    @GetMapping
    public CurrentUserResponse me(Authentication authentication) {
        LOGGER.info("Received current user request");
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith(ROLE_PREFIX))
                .map(authority -> authority.substring(ROLE_PREFIX.length()))
                .toList();
        return new CurrentUserResponse(authentication.getName(), roles);
    }
}
