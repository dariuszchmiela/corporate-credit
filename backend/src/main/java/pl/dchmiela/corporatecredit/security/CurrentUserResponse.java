package pl.dchmiela.corporatecredit.security;

import java.util.List;

public record CurrentUserResponse(String username, List<String> roles) {
}
