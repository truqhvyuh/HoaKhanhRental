package com.hoakhanh.rental.service.billing;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;

/** Mui gio nghiep vu: ngay, thang tinh theo gio Viet Nam. */
public final class BillingTime {

    public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private BillingTime() {
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    public static YearMonth currentMonth() {
        return YearMonth.now(ZONE);
    }
}
