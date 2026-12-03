package pl.dchmiela.corporatecredit.vatregistry;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record VatRegistrySearchResponse(Result result) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Result(Subject subject) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Subject(String statusVat) {
    }
}
