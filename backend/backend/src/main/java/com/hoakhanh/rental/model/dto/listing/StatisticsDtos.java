package com.hoakhanh.rental.model.dto.listing;

import java.math.BigDecimal;
import java.util.List;

public final class StatisticsDtos {
    private StatisticsDtos() {}

    public record Statistics(
            String scope,
            long totalRooms, long availableRooms, long rentedRooms,
            long pendingRooms, long draftRooms, long hiddenRooms,
            double occupancyRatePercent,
            BigDecimal expectedMonthlyRent,
            BigDecimal availableMonthlyRent,
            String moneyBasisNote,
            BigDecimal operatingExpenses,
            BigDecimal estimatedProfit
    ) {}

    public record ReminderItem(
            String type, String title, String detail, Long roomId
    ) {}

    public record Operations(
            String scope,
            long pendingListings, long pendingReports,
            long unverifiedLandlords, long hiddenRooms,
            long rentedRooms,
            BigDecimal debtAmount,
            String debtNote,
            List<ReminderItem> reminders
    ) {}
}
