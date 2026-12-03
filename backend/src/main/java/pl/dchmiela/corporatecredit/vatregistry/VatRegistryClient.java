package pl.dchmiela.corporatecredit.vatregistry;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange("/search/nip")
public interface VatRegistryClient {

    @GetExchange("/{nip}")
    VatRegistrySearchResponse searchByNip(@PathVariable String nip, @RequestParam("date") String date);
}
