package com.example.vego.account;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.vego.R;
import com.example.vego.common.BaseActivity;
import com.example.vego.data.Format;
import com.example.vego.common.UserSession;
import com.example.vego.data.api.ApiCallback;
import com.example.vego.data.api.ApiClient;
import com.example.vego.data.api.ApiModels;

import java.util.ArrayList;
import java.util.List;

/**
 * Đánh giá của khách đã đi chuyến của một nhà xe, để khách mới chọn nhà xe.
 * Mở từ điểm sao ở danh sách chuyến / vé, hoặc từ Tài khoản · Đánh giá nhà xe.
 * Dữ liệu: GET /api/v1/operators/{id}/reviews (công khai, mới nhất trước, lọc theo số sao, phân trang).
 */
public class OperatorReviewsActivity extends BaseActivity {

    private static final String EXTRA_ID = "operator_id";
    private static final String EXTRA_NAME = "operator_name";
    private static final int PAGE_SIZE = 10;

    private static final String[] TAG_CODES = { "CLEAN", "ONTIME", "STAFF" };
    private static final int[] TAG_LABELS = {
            R.string.review_tag_clean, R.string.review_tag_ontime, R.string.review_tag_staff };
    private static final int[] TAG_VIEWS = {
            R.id.tv_review_tag_1, R.id.tv_review_tag_2, R.id.tv_review_tag_3 };

    public static Intent intent(Context context, int operatorId, @Nullable String operatorName) {
        return new Intent(context, OperatorReviewsActivity.class)
                .putExtra(EXTRA_ID, operatorId)
                .putExtra(EXTRA_NAME, operatorName);
    }

    private int operatorId;
    private int stars = 0;
    private int nextPage = 0;
    private boolean loading = false;
    /** Tăng mỗi lần đổi bộ lọc để bỏ qua phản hồi của yêu cầu cũ. */
    private int generation = 0;

    private LinearLayout listReviews;
    private LinearLayout groupDistribution;
    private TextView tvStatus;
    private TextView btnMore;
    private TextView[] chips;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreenContent(R.layout.activity_operator_reviews);

        operatorId = getIntent().getIntExtra(EXTRA_ID, 0);
        String name = getIntent().getStringExtra(EXTRA_NAME);
        ((TextView) findViewById(R.id.tv_title)).setText(name == null || name.isEmpty()
                ? getString(R.string.operators_title) : name);

        listReviews = findViewById(R.id.list_reviews);
        groupDistribution = findViewById(R.id.group_distribution);
        tvStatus = findViewById(R.id.tv_status);
        btnMore = findViewById(R.id.btn_load_more);
        chips = new TextView[] {
                findViewById(R.id.chip_all), findViewById(R.id.chip_5), findViewById(R.id.chip_4),
                findViewById(R.id.chip_3), findViewById(R.id.chip_2), findViewById(R.id.chip_1) };

        setupBackButton(this::finish);
        for (int i = 0; i < chips.length; i++) {
            // chip 0 = Tất cả, chip 1..5 = 5..1 sao
            final int value = i == 0 ? 0 : 6 - i;
            chips[i].setOnClickListener(v -> selectStars(value));
        }
        btnMore.setOnClickListener(v -> loadPage());

        if (operatorId <= 0) {
            tvStatus.setText(R.string.operator_reviews_empty);
            return;
        }
        updateChips();
        loadPage();
    }

    private void selectStars(int value) {
        if (value == stars) return;
        stars = value;
        generation++;
        nextPage = 0;
        loading = false;
        listReviews.removeAllViews();
        btnMore.setVisibility(View.GONE);
        updateChips();
        loadPage();
    }

    private void updateChips() {
        for (int i = 0; i < chips.length; i++) {
            int value = i == 0 ? 0 : 6 - i;
            chips[i].setSelected(value == stars);
        }
    }

    private void loadPage() {
        if (loading) return;
        loading = true;
        btnMore.setVisibility(View.GONE);
        tvStatus.setVisibility(View.VISIBLE);
        tvStatus.setText(R.string.operator_reviews_loading);
        final int requestGeneration = generation;
        final int page = nextPage;
        ApiClient.api().operatorReviews(operatorId, stars, page, PAGE_SIZE)
                .enqueue(new ApiCallback<ApiModels.OperatorReviews>(this) {
                    @Override
                    protected void onSuccess(@Nullable ApiModels.OperatorReviews body) {
                        if (requestGeneration != generation || body == null) return;
                        bindSummary(body.operator);
                        List<ApiModels.OperatorReview> items = body.items == null
                                ? new ArrayList<>() : body.items;
                        LayoutInflater inflater = LayoutInflater.from(OperatorReviewsActivity.this);
                        for (ApiModels.OperatorReview review : items) {
                            listReviews.addView(bindReview(inflater, review));
                        }
                        nextPage = page + 1;
                        boolean empty = listReviews.getChildCount() == 0;
                        tvStatus.setVisibility(empty ? View.VISIBLE : View.GONE);
                        tvStatus.setText(R.string.operator_reviews_empty);
                        btnMore.setVisibility(body.hasMore ? View.VISIBLE : View.GONE);
                    }

                    @Override
                    protected void onError(ApiModels.ApiError error) {
                        if (requestGeneration != generation) return;
                        tvStatus.setVisibility(listReviews.getChildCount() == 0 ? View.VISIBLE : View.GONE);
                        tvStatus.setText(error.message);
                        if (listReviews.getChildCount() > 0) btnMore.setVisibility(View.VISIBLE);
                        showError(error);
                    }

                    @Override
                    protected void onDone() {
                        if (requestGeneration == generation) loading = false;
                    }
                });
    }

    /** Điểm trung bình + 5 thanh phân bố (số liệu của cả nhà xe, không phụ thuộc bộ lọc). */
    private void bindSummary(@Nullable ApiModels.OperatorDetail operator) {
        if (operator == null) return;
        ((TextView) findViewById(R.id.tv_avg)).setText(Format.rating(operator.rating));
        ((TextView) findViewById(R.id.tv_avg_stars)).setText(starText((int) Math.round(operator.rating)));
        ((TextView) findViewById(R.id.tv_total)).setText(
                getString(R.string.operator_reviews_count, Format.count(operator.reviewCount)));

        groupDistribution.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        int[] distribution = operator.distribution == null ? new int[5] : operator.distribution;
        long total = 0;
        for (int n : distribution) total += n;
        for (int i = 0; i < 5; i++) {
            int count = i < distribution.length ? distribution[i] : 0;
            View row = inflater.inflate(R.layout.item_rating_bar, groupDistribution, false);
            ((TextView) row.findViewById(R.id.tv_bar_label)).setText((5 - i) + " ★");
            ((TextView) row.findViewById(R.id.tv_bar_count)).setText(Format.count(count));
            setWeight(row.findViewById(R.id.v_bar_fill), total == 0 ? 0 : count);
            setWeight(row.findViewById(R.id.v_bar_rest), total == 0 ? 1 : (float) (total - count));
            groupDistribution.addView(row);
        }
    }

    private static void setWeight(View view, float weight) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) view.getLayoutParams();
        lp.weight = weight;
        view.setLayoutParams(lp);
    }

    private View bindReview(LayoutInflater inflater, ApiModels.OperatorReview review) {
        View card = inflater.inflate(R.layout.item_review_card, listReviews, false);
        String author = review.author == null || review.author.isEmpty() ? "Khách VéGo" : review.author;
        ((TextView) card.findViewById(R.id.tv_review_initials)).setText(UserSession.initialsOf(author));
        ((TextView) card.findViewById(R.id.tv_review_author)).setText(author);
        ((TextView) card.findViewById(R.id.tv_review_stars)).setText(starText(review.rating));

        String travelDate = displayDate(review.travelDate);
        String postedDate = displayDate(review.createdAt);
        ((TextView) card.findViewById(R.id.tv_review_date)).setText(postedDate);

        TextView comment = card.findViewById(R.id.tv_review_comment);
        if (review.comment == null || review.comment.trim().isEmpty()) {
            comment.setVisibility(View.GONE);
        } else {
            comment.setText(review.comment.trim());
        }

        // Chỉ hiện các nhãn app biết; mã lạ từ server bị bỏ qua
        View tagGroup = card.findViewById(R.id.group_review_tags);
        int shown = 0;
        for (int i = 0; i < TAG_VIEWS.length; i++) {
            TextView tag = card.findViewById(TAG_VIEWS[i]);
            boolean has = review.tags != null && review.tags.contains(TAG_CODES[i]);
            tag.setVisibility(has ? View.VISIBLE : View.GONE);
            if (has) {
                tag.setText(TAG_LABELS[i]);
                shown++;
            }
        }
        tagGroup.setVisibility(shown > 0 ? View.VISIBLE : View.GONE);

        TextView trip = card.findViewById(R.id.tv_review_trip);
        if (review.route == null || review.route.isEmpty()) {
            trip.setVisibility(View.GONE);
        } else if (travelDate.isEmpty()) {
            trip.setText(review.route);
        } else {
            trip.setText(getString(R.string.operator_review_trip, review.route, travelDate));
        }
        return card;
    }

    /** ★ vàng cho số sao đã chấm, ★ xám cho phần còn lại (đủ 5 ngôi). */
    private CharSequence starText(int rating) {
        int filled = Math.max(0, Math.min(5, rating));
        SpannableString text = new SpannableString("★★★★★");
        text.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.vego_star)),
                0, filled, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (filled < 5) {
            text.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.vego_star_off)),
                    filled, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return text;
    }

    /** "2026-11-19" hoặc "2026-11-20T08:15:30Z" -> "19/11/2026"; không đọc được thì để trống. */
    static String displayDate(@Nullable String iso) {
        if (iso == null || iso.length() < 10) return "";
        String d = iso.substring(0, 10);
        if (d.charAt(4) != '-' || d.charAt(7) != '-') return "";
        return d.substring(8, 10) + "/" + d.substring(5, 7) + "/" + d.substring(0, 4);
    }
}
