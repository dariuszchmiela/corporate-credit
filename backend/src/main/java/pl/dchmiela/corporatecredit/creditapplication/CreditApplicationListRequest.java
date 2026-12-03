package pl.dchmiela.corporatecredit.creditapplication;

public record CreditApplicationListRequest(ApplicationStatus status, Integer page, Integer size, String sort) {
}
