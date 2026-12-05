package org.imvuconnect;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Color;
import android.widget.*;

public class PlayerLookup extends Activity {

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(1);
        layout.setPadding(32,32,32,32);
        layout.setBackgroundColor(Color.rgb(17,20,28));

        TextView title = new TextView(this);
        title.setText("Player Lookup");
        title.setTextSize(26);
        title.setTextColor(Color.WHITE);
        layout.addView(title);

        EditText username = new EditText(this);
        username.setHint("Enter IMVU username");
        username.setSingleLine(true);
        username.setTextColor(Color.WHITE);
        username.setHintTextColor(Color.GRAY);
        layout.addView(username);

        Button search = new Button(this);
        search.setText("Search Public Profile");
        layout.addView(search);

        search.setOnClickListener(v -> {
            String name = username.getText()
                .toString().trim();

            if(name.isEmpty()) {
                username.setError("Enter a username");
                return;
            }

            Uri url = Uri.parse(
                "https://www.imvu.com/catalog/web_mypage.php"
            ).buildUpon()
             .appendQueryParameter("user",name)
             .build();

            try {
                startActivity(new Intent(
                    Intent.ACTION_VIEW,url));
            } catch(Exception e) {
                Toast.makeText(this,
                    "Unable to open profile",
                    Toast.LENGTH_SHORT).show();
            }
        });

        TextView notice = new TextView(this);
        notice.setText(
            "Only publicly available profile information " +
            "can be viewed."
        );
        notice.setTextColor(Color.GRAY);
        layout.addView(notice);

        Button back = new Button(this);
        back.setText("Back");
        back.setOnClickListener(v -> finish());
        layout.addView(back);

        setContentView(layout);
    }
}
