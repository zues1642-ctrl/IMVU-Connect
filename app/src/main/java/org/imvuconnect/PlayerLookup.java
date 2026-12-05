package org.imvuconnect;

import android.app.Activity;
import android.os.Bundle;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.*;
import org.json.JSONArray;

public class PlayerLookup extends Activity {

    private final int BG = 0xFF17181C;
    private final int PANEL = 0xFF222329;
    private final int RED = 0xFFE32636;

    private EditText username;
    private WebView browser;
    private LinearLayout history;
    private TextView status;

    private int dp(int n) {
        return (int)(n * getResources()
            .getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(12));
        return d;
    }

    private TextView label(String text, int size) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setPadding(dp(8),dp(8),dp(8),dp(8));
        return t;
    }

    private Button button(String text, int color) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackground(shape(color));
        return b;
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setBackgroundColor(BG);
        root.setPadding(dp(16),dp(16),dp(16),dp(12));

        root.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(dp(16)+i.getSystemWindowInsetLeft(),
                dp(16)+i.getSystemWindowInsetTop(),
                dp(16)+i.getSystemWindowInsetRight(),
                dp(12)+i.getSystemWindowInsetBottom());
            return i.consumeSystemWindowInsets();
        });

        Button back = button("Back to Dashboard",PANEL);
        back.setOnClickListener(v->finish());
        root.addView(back);

        TextView title = label("PROFILE VIEWER",26);
        title.setGravity(17);
        title.setBackground(new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xFF791C25,BG}));
        root.addView(title);

        username = new EditText(this);
        username.setSingleLine(true);
        username.setHint("Enter IMVU username");
        username.setTextColor(Color.WHITE);
        username.setHintTextColor(0xFF999BA5);
        username.setPadding(dp(12),dp(12),dp(12),dp(12));
        username.setBackground(shape(PANEL));
        root.addView(username);

        Button search = button("Search Profile",RED);
        root.addView(search);
        search.setOnClickListener(v->
            searchProfile(username.getText().toString()));

        status = label("Public profile lookup",13);
        root.addView(status);

        history = new LinearLayout(this);
        history.setOrientation(1);
        root.addView(history);

        browser = new WebView(this);
        browser.setBackgroundColor(BG);
        browser.getSettings().setJavaScriptEnabled(false);
        browser.getSettings().setAllowFileAccess(false);
        browser.getSettings().setAllowContentAccess(false);

        browser.setWebViewClient(new WebViewClient(){
            @Override
            public boolean shouldOverrideUrlLoading(
                WebView view,
                android.webkit.WebResourceRequest request) {

                Uri u = request.getUrl();
                String host = u.getHost();

                return !"https".equals(u.getScheme())
                    || host == null
                    || !(host.equals("imvu.com")
                    || host.endsWith(".imvu.com"));
            }
        });

        root.addView(browser,
            new LinearLayout.LayoutParams(-1,0,1));

        setContentView(root);
        root.requestApplyInsets();
        showHistory();
    }

    private void searchProfile(String value) {
        String name = value.trim();

        if(!name.matches("[A-Za-z0-9_.-]{1,64}")){
            username.setError("Enter a valid IMVU username");
            return;
        }

        username.setText(name);
        saveHistory(name);

        Uri url = Uri.parse(
            "https://www.imvu.com/catalog/web_mypage.php"
        ).buildUpon()
         .appendQueryParameter("user",name)
         .build();

        status.setText("Viewing profile: "+name);
        history.setVisibility(View.GONE);
        browser.loadUrl(url.toString());
    }

    private JSONArray recent() {
        try {
            return new JSONArray(getSharedPreferences(
                "lookup_history",MODE_PRIVATE
            ).getString("recent","[]"));
        } catch(Exception e) {
            return new JSONArray();
        }
    }

    private void saveHistory(String name) {
        JSONArray old = recent();
        JSONArray next = new JSONArray();
        next.put(name);

        for(int i=0;i<old.length() && next.length()<20;i++){
            String item = old.optString(i);
            if(!item.equalsIgnoreCase(name))
                next.put(item);
        }

        getSharedPreferences("lookup_history",MODE_PRIVATE)
            .edit().putString("recent",next.toString()).apply();
    }

    private void showHistory() {
        history.removeAllViews();
        history.setVisibility(View.VISIBLE);
        history.addView(label("RECENT LOOKUPS",14));

        JSONArray records = recent();

        for(int i=0;i<Math.min(records.length(),3);i++){
            final String name = records.optString(i);
            Button item = button(name,PANEL);
            item.setOnClickListener(v->searchProfile(name));
            history.addView(item);
        }

        Button clear = button("Clear Search History",PANEL);
        clear.setOnClickListener(v->{
            getSharedPreferences("lookup_history",MODE_PRIVATE)
                .edit().remove("recent").apply();
            showHistory();
        });
        history.addView(clear);
    }

    @Override
    protected void onDestroy() {
        if(browser!=null){
            browser.stopLoading();
            browser.destroy();
        }
        super.onDestroy();
    }
}
