package pl.dchmiela.corporatecredit.creditapplication;

import java.util.List;

public record PageResult<T>(List<T> content, int page, int size, long totalElements) {

    public int totalPages() {
        return (int) Math.ceilDiv(totalElements, (long) size);
    }
}
