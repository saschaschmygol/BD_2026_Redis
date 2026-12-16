package ru.example.hosting.dto;

import jakarta.validation.constraints.*;
import ru.example.hosting.model.ServerStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class Requests {
    private Requests() {}
    public record DataCenterCreate(@NotBlank String name, @NotBlank String location) {}
    public record ClientCreate(@NotBlank String name, @Email @NotBlank String email) {}
    public record ServerCreate(@NotBlank String hostname, @Positive int cpuCores, @Positive int ramGb,
                               @NotNull ServerStatus status, @NotNull Long dataCenterId,
                               @NotBlank String warrantySerial, @NotNull LocalDate warrantyValidUntil) {}
    public record RentalCreate(@NotNull Long clientId, @NotNull Long serverId, @NotNull LocalDate startDate,
                               LocalDate endDate, @NotNull @DecimalMin("0.01") BigDecimal monthlyPrice) {}
}
