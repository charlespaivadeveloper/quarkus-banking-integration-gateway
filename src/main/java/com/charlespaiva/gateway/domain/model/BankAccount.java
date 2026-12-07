package com.charlespaiva.gateway.domain.model;

import lombok.Builder;
import lombok.NonNull;
import lombok.Value;

@Value
@Builder
public class BankAccount {
    @NonNull String ispb;
    @NonNull String branch;
    @NonNull String accountNumber;
}
