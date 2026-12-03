package pl.dchmiela.corporatecredit.creditapplication;

public record CreditApplicationQuery(ApplicationStatus status, int page, int size, ApplicationSort sort) {
}
