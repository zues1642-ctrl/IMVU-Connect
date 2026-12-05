package org.imvuconnect;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.*;
import android.view.ViewGroup;

public class CatalogViewer extends Activity {

    private WebView browser;

    private final int BG = 0xff17181C;
    private final int PANEL = 0xff24252B;
    private final int RED = 0xffD92535;

    private int dp(int n) {
        return (int)(n * getResources()
            .getDisplayMetrics().density);
    }

    private GradientDrawable shape(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(12));
        return d;
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(dp(16),dp(16),dp(16),dp(16));
        root.setBackgroundColor(BG);

        TextView title = new TextView(this);
        title.setText("CATALOG VIEWER");
        title.setTextSize(26);
        title.setTextColor(Color.WHITE);
        root.addView(title);

        TextView description = new TextView(this);
        description.setText("Explore public IMVU products");
        description.setTextColor(Color.LTGRAY);
        description.setPadding(0,dp(8),0,dp(16));
        root.addView(description);

        EditText input = new EditText(this);
        input.setHint("Enter product ID");
        input.setSingleLine(true);
        input.setInputType(2);
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.GRAY);
        input.setPadding(dp(12),dp(12),dp(12),dp(12));
        input.setBackground(shape(PANEL));
        root.addView(input);

        Button search = new Button(this);
        search.setText("SEARCH PRODUCT");
        search.setTextColor(Color.WHITE);
        search.setBackground(shape(RED));

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-1,dp(48));
        lp.setMargins(0,dp(12),0,dp(12));
        root.addView(search,lp);

        browser = new WebView(this);
        browser.setBackgroundColor(BG);
        browser.setWebViewClient(new WebViewClient());
        browser.getSettings().setJavaScriptEnabled(true);
        browser.getSettings().setDomStorageEnabled(true);
        browser.getSettings().setAllowFileAccess(false);
        browser.getSettings().setAllowContentAccess(false);

        root.addView(browser,
            new LinearLayout.LayoutParams(-1,0,1));

        search.setOnClickListener(v -> {
            String id = input.getText().toString().trim();

            if(!id.matches("[0-9]{1,15}")) {
                input.setError("Enter a valid product ID");
                return;
            }

            browser.loadUrl(
                "https://www.imvu.com/shop/product.php?products_id="
                + id
            );
        });

        Button back = new Button(this);
        back.setText("Back to Dashboard");
        back.setTextColor(Color.WHITE);
        back.setBackground(shape(PANEL));
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);
        String initialId =
            getIntent().getStringExtra("product_id");

        if(initialId != null &&
           initialId.matches("[0-9]{1,15}")) {
            input.setText(initialId);
            search.performClick();
        }

    }

    @Override
    protected void onDestroy() {
        if(browser != null) {
            browser.stopLoading();
            browser.destroy();
        }
        super.onDestroy();
    }
}
