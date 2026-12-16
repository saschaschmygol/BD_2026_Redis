package ru.example.hosting.dto;

import ru.example.hosting.model.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public final class Views {
    private Views() {}
    public record DataCenterView(Long id, String name, String location) {
        public static DataCenterView of(DataCenter x) { return new DataCenterView(x.getId(), x.getName(), x.getLocation()); }
    }
    public record ClientView(Long id, String name, String email) {
        public static ClientView of(Client x) { return new ClientView(x.getId(), x.getName(), x.getEmail()); }
    }
    public record WarrantyView(Long id, String serialNumber, LocalDate validUntil) {
        public static WarrantyView of(WarrantyCard x) { return new WarrantyView(x.getId(), x.getSerialNumber(), x.getValidUntil()); }
    }
    public record ServerView(Long id, String hostname, int cpuCores, int ramGb, ServerStatus status,
                             long version, DataCenterView dataCenter, WarrantyView warranty) {
        public static ServerView of(Server x) { return new ServerView(x.getId(), x.getHostname(), x.getCpuCores(), x.getRamGb(), x.getStatus(), x.getVersion(), DataCenterView.of(x.getDataCenter()), x.getWarrantyCard() == null ? null : WarrantyView.of(x.getWarrantyCard())); }
    }
    public record RentalView(Long id, LocalDate startDate, LocalDate endDate, BigDecimal monthlyPrice,
                             ClientView client, ServerView server) {
        public static RentalView of(Rental x) { return new RentalView(x.getId(), x.getStartDate(), x.getEndDate(), x.getMonthlyPrice(), ClientView.of(x.getClient()), ServerView.of(x.getServer())); }
    }
    public record ServerRentalCount(Long serverId, String hostname, long rentalCount) {}
}
