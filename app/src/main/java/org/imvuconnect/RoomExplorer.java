package org.imvuconnect;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.*;

public class RoomExplorer extends Activity {

    private WebView browser;

    private final int BG = 0xff17181C;
    private final int PANEL = 0xff24252B;
    private final int RED = 0xffD92535;

    private int dp(int n) {
        return (int)(n * getResources()
            .getDisplayMetrics().density);
    }

    private Button button(String text,int color) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(12));
        b.setBackground(bg);

        return b;
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(dp(16),dp(16),dp(16),dp(16));
        root.setBackgroundColor(BG);

        TextView title = new TextView(this);
        title.setText("ROOM EXPLORER");
        title.setTextSize(26);
        title.setTextColor(Color.WHITE);
        root.addView(title);

        TextView description = new TextView(this);
        description.setText(
            "Explore available rooms and manage your own room history."
        );
        description.setTextColor(Color.LTGRAY);
        description.setPadding(0,dp(8),0,dp(16));
        root.addView(description);


TextView designTitle = new TextView(this);
designTitle.setText("ROOM DESIGNS");
designTitle.setTextSize(22);
designTitle.setTextColor(Color.WHITE);
root.addView(designTitle);

android.widget.Spinner searchType =
    new android.widget.Spinner(this);

String[] types = {
    "Furniture ID",
    "Room Shell ID"
};

android.widget.ArrayAdapter<String> adapter =
    new android.widget.ArrayAdapter<>(
        this,
        android.R.layout.simple_spinner_item,
        types
    );

adapter.setDropDownViewResource(
    android.R.layout.simple_spinner_dropdown_item
);

searchType.setAdapter(adapter);
root.addView(searchType);

android.widget.EditText designInput =
    new android.widget.EditText(this);

designInput.setHint("Enter product ID");
designInput.setSingleLine(true);
designInput.setTextColor(Color.WHITE);
designInput.setHintTextColor(Color.GRAY);
designInput.setInputType(
    android.text.InputType.TYPE_CLASS_NUMBER
);

root.addView(designInput);

Button designSearch = button("SEARCH DESIGN",RED);
root.addView(designSearch);

designSearch.setOnClickListener(v -> {
    String id = designInput.getText()
        .toString().trim();

    if(!id.matches("[0-9]{1,15}")) {
        designInput.setError("Enter a valid product ID");
        return;
    }

    Intent intent = new Intent(
        this,CatalogViewer.class
    );

    intent.putExtra("product_id",id);
    startActivity(intent);
});

Button rooms = button("Browse IMVU Rooms",RED);
        root.addView(rooms);

        Button history = button("My Room History",PANEL);
        root.addView(history);

        browser = new WebView(this);
        browser.setBackgroundColor(BG);
        browser.setWebViewClient(new WebViewClient());
        browser.getSettings().setJavaScriptEnabled(true);
        browser.getSettings().setDomStorageEnabled(true);
        browser.getSettings().setAllowFileAccess(false);
        browser.getSettings().setAllowContentAccess(false);

        root.addView(browser,
            new LinearLayout.LayoutParams(-1,0,1));

        rooms.setOnClickListener(v ->
            browser.loadUrl("https://www.imvu.com/next/")
        );

        history.setOnClickListener(v ->
            startActivity(new Intent(
                this,ActivityDashboard.class))
        );

        Button back = button("Back to Dashboard",PANEL);
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);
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
