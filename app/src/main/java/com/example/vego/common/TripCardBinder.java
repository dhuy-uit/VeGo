package com.example.vego.common;

import android.content.Context;
import android.graphics.Paint;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.vego.R;
import com.example.vego.data.Format;
import com.example.vego.data.Ticket;
import com.example.vego.data.Trip;
import com.example.vego.account.OperatorReviewsActivity;

import java.util.Calendar;

/** Gắn dữ liệu một chuyến xe vào layout view_trip_card. */
public final class TripCardBinder {

    private TripCardBinder() { }

    /** Thẻ ở Danh sách / Chi tiết: badge cam "Còn N ghế". */
    public static void bindWithSeatsLeft(View card, Trip trip, Calendar date) {
        bind(card, trip, date);
        setBadge(card, "Còn " + trip.seatsLeft + " ghế", false);
    }

    /** Thẻ có nhãn tùy chọn (vd "Phù hợp sở thích" ở màn Gợi ý). */
    public static void bindWithBadge(View card, Trip trip, Calendar date, String label, boolean mint) {
        bind(card, trip, date);
        setBadge(card, label, mint);
    }

    /** Thẻ ở Xác nhận / Thành công: badge xanh "Ghế A05". */
    public static void bindWithSeat(View card, Trip trip, Calendar date, String seat) {
        bind(card, trip, date);
        setBadge(card, "Ghế " + seat, true);
    }

    /** Thẻ ở Vé điện tử: dựng từ thông tin vé đã đặt. */
    public static void bindTicket(View card, Ticket t) {
        double rating = t.tripRating;
        text(card, R.id.tv_operator, t.operator);
        text(card, R.id.tv_bus_name, t.busName);
        text(card, R.id.tv_rating, Format.ratingWithCount(rating, t.reviewCount));
        linkToReviews(card, t.operatorId, t.operator);
        text(card, R.id.tv_depart_time, t.departTime());
        text(card, R.id.tv_origin, t.origin);
        int h = t.durationMinutes / 60, m = t.durationMinutes % 60;
        text(card, R.id.tv_duration, m == 0 ? h + " giờ" : h + " giờ " + m + " phút");
        text(card, R.id.tv_arrive_time, t.arriveTime());
        int offset = t.arriveDayOffset();
        text(card, R.id.tv_destination, offset > 0 ? t.destination + " · +" + offset + " ngày" : t.destination);
        text(card, R.id.tv_trip_date, "Ngày đi: " + Format.date(t.date));
        text(card, R.id.tv_price, Format.money(t.price));
        setBadge(card, "Ghế " + t.seat, true);
    }

    private static void bind(View card, Trip trip, Calendar date) {
        text(card, R.id.tv_operator, trip.operator);
        text(card, R.id.tv_bus_name, trip.busName);
        text(card, R.id.tv_rating, trip.ratingText());
        linkToReviews(card, trip.operatorId, trip.operator);
        text(card, R.id.tv_depart_time, trip.departTime());
        text(card, R.id.tv_origin, trip.origin);
        text(card, R.id.tv_duration, trip.durationText());
        text(card, R.id.tv_arrive_time, trip.arriveTime());
        int offset = trip.arriveDayOffset();
        text(card, R.id.tv_destination, offset > 0
                ? trip.destination + " · +" + offset + " ngày"
                : trip.destination);
        text(card, R.id.tv_trip_date, "Ngày đi: " + Format.date(date));
        text(card, R.id.tv_price, Format.money(trip.price));
    }

    /** Chạm vào điểm sao: xem đánh giá của khách đã đi để chọn nhà xe (không chọn nhầm cả thẻ chuyến). */
    private static void linkToReviews(View card, int operatorId, String operatorName) {
        TextView rating = card.findViewById(R.id.tv_rating);
        if (operatorId <= 0) {
            rating.setOnClickListener(null);
            rating.setClickable(false);
            return;
        }
        rating.setPaintFlags(rating.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        rating.setContentDescription(card.getContext().getString(R.string.cd_operator_reviews, operatorName));
        rating.setOnClickListener(v -> {
            Context context = v.getContext();
            context.startActivity(OperatorReviewsActivity.intent(context, operatorId, operatorName));
        });
    }

    private static void setBadge(View card, String label, boolean mint) {
        TextView badge = card.findViewById(R.id.tv_trip_badge);
        badge.setText(label);
        badge.setBackgroundResource(mint ? R.drawable.bg_badge_mint : R.drawable.bg_badge_orange);
        badge.setTextColor(ContextCompat.getColor(card.getContext(),
                mint ? R.color.vego_primary : R.color.vego_orange_text));
    }

    private static void text(View root, int id, CharSequence value) {
        ((TextView) root.findViewById(id)).setText(value);
    }
}
