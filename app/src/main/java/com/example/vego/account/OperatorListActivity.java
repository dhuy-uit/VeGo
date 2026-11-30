package com.example.vego.account;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.example.vego.R;
import com.example.vego.common.BaseActivity;
import com.example.vego.data.Format;
import com.example.vego.data.api.ApiCallback;
import com.example.vego.data.api.ApiClient;
import com.example.vego.data.api.ApiModels;

import java.util.List;

/**
 * Tài khoản · Đánh giá nhà xe: danh sách nhà xe với điểm trung bình (cùng con số ở danh sách chuyến);
 * chạm vào một nhà xe để đọc đánh giá của khách đã đi trước đó.
 */
public class OperatorListActivity extends BaseActivity {

    private LinearLayout list;
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireLogin()) return;
        setScreenContent(R.layout.activity_operator_list);
        list = findViewById(R.id.list_operators);
        tvStatus = findViewById(R.id.tv_status);
        setupBackButton(this::finish);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (list == null) return;
        ApiClient.api().operators().enqueue(new ApiCallback<List<ApiModels.OperatorSummary>>(this) {
            @Override
            protected void onSuccess(@Nullable List<ApiModels.OperatorSummary> body) {
                render(body);
            }

            @Override
            protected void onError(ApiModels.ApiError error) {
                if (list.getChildCount() == 0) tvStatus.setText(error.message);
                showError(error);
            }
        });
    }

    private void render(@Nullable List<ApiModels.OperatorSummary> operators) {
        list.removeAllViews();
        if (operators == null || operators.isEmpty()) {
            tvStatus.setVisibility(View.VISIBLE);
            tvStatus.setText(R.string.operator_reviews_empty);
            return;
        }
        tvStatus.setVisibility(View.GONE);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (ApiModels.OperatorSummary op : operators) {
            View row = inflater.inflate(R.layout.item_operator_row, list, false);
            ((TextView) row.findViewById(R.id.tv_operator_initials)).setText(initials(op.name));
            ((TextView) row.findViewById(R.id.tv_operator_name)).setText(op.name);
            ((TextView) row.findViewById(R.id.tv_operator_count)).setText(
                    getString(R.string.operator_reviews_count, Format.count(op.reviewCount)));
            ((TextView) row.findViewById(R.id.tv_operator_rating)).setText(Format.rating(op.rating) + " ★");
            row.setOnClickListener(v -> startActivity(OperatorReviewsActivity.intent(this, op.id, op.name)));
            list.addView(row);
        }
    }

    /** "Phương Trang" -> "PT"; "Hoàng Long" -> "HL". */
    private static String initials(@Nullable String name) {
        if (name == null || name.trim().isEmpty()) return "?";
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1).toUpperCase();
        return parts.length == 1 ? first : first + parts[parts.length - 1].substring(0, 1).toUpperCase();
    }
}
