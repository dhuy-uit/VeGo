package com.example.vego.booking;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;

import com.example.vego.R;
import com.example.vego.common.BaseActivity;

import java.net.URISyntaxException;

/**
 * Mở trang thanh toán của cổng (VNPay / trang mô phỏng) trong WebView.
 * Khi cổng chuyển về trang kết quả của server (resultUrl), màn này đóng lại;
 * màn Thanh toán sẽ hỏi server để biết kết quả thật (không tin kết quả hiển thị trên trang).
 */
public class PaymentWebActivity extends BaseActivity {

    private static final String EXTRA_URL = "url";
    private static final String EXTRA_RESULT_URL = "result_url";
    private static final String EXTRA_TITLE = "title";

    /**
     * Môi trường thử nghiệm của VNPay: thẻ NCB test công khai trong tài liệu sandbox của VNPay
     * (không phải thẻ thật, chỉ dùng được trên sandbox). App điền sẵn để mỗi lần test không phải gõ lại;
     * KHÔNG tự bấm nút, bạn vẫn xem lại và bấm "Tiếp tục" / nhập OTP.
     */
    private static final String SANDBOX_HOST = "sandbox.vnpayment.vn";
    private static final String TEST_CARD_NUMBER = "9704198526191432198";
    private static final String TEST_CARD_HOLDER = "NGUYEN VAN A";
    private static final String TEST_CARD_DATE = "07/15";
    private static final String TEST_OTP = "123456";

    private WebView web;
    private String resultUrl;

    public static Intent intent(Context context, String payUrl, String resultUrl, String title) {
        return new Intent(context, PaymentWebActivity.class)
                .putExtra(EXTRA_URL, payUrl)
                .putExtra(EXTRA_RESULT_URL, resultUrl)
                .putExtra(EXTRA_TITLE, title);
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setScreenContent(R.layout.activity_payment_web);

        resultUrl = getIntent().getStringExtra(EXTRA_RESULT_URL);
        ((TextView) findViewById(R.id.tv_title)).setText(getIntent().getStringExtra(EXTRA_TITLE));
        ProgressBar progress = findViewById(R.id.progress);

        web = findViewById(R.id.web);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);       // trang của cổng thanh toán cần JavaScript
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progress.setProgress(newProgress);
                progress.setVisibility(newProgress >= 100 ? View.INVISIBLE : View.VISIBLE);
            }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handle(request.getUrl().toString());
            }

            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                if (isResult(url)) finishWithResult();
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (isSandbox(url)) view.evaluateJavascript(autofillScript(), null);
            }
        });

        setupBackButton(this::finish);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (web.canGoBack()) web.goBack();
                else finish();
            }
        });

        if (savedInstanceState == null) {
            web.loadUrl(getIntent().getStringExtra(EXTRA_URL));
        } else {
            web.restoreState(savedInstanceState);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        web.saveState(outState);
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }

    private static boolean isSandbox(String url) {
        if (url == null) return false;
        Uri uri = Uri.parse(url);
        return "https".equals(uri.getScheme()) && SANDBOX_HOST.equals(uri.getHost());
    }

    /**
     * Điền thẻ test vào các ô nhập của trang sandbox (trang đổi giao diện theo bước nên thử lại vài lần).
     * Nhận ô theo id / name / placeholder; ô đã có chữ thì không ghi đè. Không điền được thì trang vẫn dùng bình thường.
     */
    private static String autofillScript() {
        return "(function(){"
                + "var rules=[[/card.?number|cardnumber|so.?the|s\\u1ed1 th\\u1ebb/i,'" + TEST_CARD_NUMBER + "'],"
                + "[/holder|ten.?chu|t\\u00ean ch\\u1ee7/i,'" + TEST_CARD_HOLDER + "'],"
                + "[/date|ngay|phat.?hanh|ph\\u00e1t h\\u00e0nh|expir/i,'" + TEST_CARD_DATE + "'],"
                + "[/otp/i,'" + TEST_OTP + "']];"
                + "var setter=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set;"
                + "function fill(){var inputs=document.querySelectorAll('input');"
                + "for(var i=0;i<inputs.length;i++){var el=inputs[i];"
                + "if(el.type==='hidden'||el.type==='password'||el.type==='checkbox'||el.type==='radio'||el.type==='submit'||el.type==='button')continue;"
                + "if(el.value)continue;"
                + "var key=(el.id||'')+' '+(el.name||'')+' '+(el.placeholder||'');"
                + "for(var r=0;r<rules.length;r++){if(rules[r][0].test(key)){"
                + "setter.call(el,rules[r][1]);"
                + "el.dispatchEvent(new Event('input',{bubbles:true}));"
                + "el.dispatchEvent(new Event('change',{bubbles:true}));break;}}}}"
                + "var n=0;fill();var t=setInterval(function(){fill();if(++n>=8)clearInterval(t);},600);"
                + "})();";
    }

    private boolean isResult(String url) {
        return resultUrl != null && url != null && url.startsWith(resultUrl);
    }

    /** true = app tự xử lý, WebView không tải địa chỉ này. */
    private boolean handle(String url) {
        if (isResult(url)) {
            finishWithResult();
            return true;
        }
        if (url.startsWith("http://") || url.startsWith("https://")) return false;
        // Link mở ứng dụng ngoài (intent:// của app ngân hàng...)
        try {
            Intent intent = url.startsWith("intent:")
                    ? Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
                    : new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            intent.setComponent(null);
            try {
                startActivity(intent);
            } catch (ActivityNotFoundException e) {
                String fallback = intent.getStringExtra("browser_fallback_url");
                if (fallback != null) web.loadUrl(fallback);
            }
        } catch (URISyntaxException ignored) {
            // link hỏng: bỏ qua
        }
        return true;
    }

    private void finishWithResult() {
        if (isFinishing()) return;
        setResult(Activity.RESULT_OK);
        finish();
    }
}
