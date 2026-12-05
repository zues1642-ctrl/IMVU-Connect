package org.imvuconnect;

import android.app.*;
import android.os.*;
import android.graphics.Color;
import android.database.Cursor;
import android.content.ContentValues;
import android.widget.*;

public class ActivityDashboard extends Activity {

    private ActivityDatabase db;
    private LinearLayout content;

    private final int BG = Color.rgb(17,20,28);
    private final int PANEL = Color.rgb(32,37,51);
    private final int ACCENT = Color.rgb(128,100,223);

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        db = new ActivityDatabase(this);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(1);
        content.setPadding(24,24,24,24);
        content.setBackgroundColor(BG);

        scroll.setBackgroundColor(BG);
        scroll.addView(content);
        setContentView(scroll);

        home();
    }

    private void heading(String text) {
        TextView title = new TextView(this);
        title.setText(text);
        title.setTextColor(Color.WHITE);
        title.setTextSize(24);
        title.setPadding(0,20,0,20);
        content.addView(title);
    }

    private void button(String name, Runnable action) {
        Button b = new Button(this);
        b.setText(name);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(PANEL)
        );
        content.addView(b);
        b.setOnClickListener(v -> action.run());
    }

    private void home() {
        content.removeAllViews();

        heading("Activity Dashboard");
        button("Player Lookup", () -> startActivity(new android.content.Intent(this,PlayerLookup.class)));

        button("Room History",
            () -> showRecords("rooms","Room History"));

        button("Outfit History",
            () -> showRecords("outfits","Outfit History"));

        button("Wardrobe Inventory",
            () -> showRecords("wardrobe","Wardrobe"));

        button("Favorites",
            () -> showRecords("favorites","Favorites"));

        button("Privacy Controls", () -> privacy());

        button("Return to IMVU Connect", () -> finish());
    }

    private void showRecords(String table, String title) {
        content.removeAllViews();

        heading(title);

        EditText search = new EditText(this);
        search.setHint("Search records...");
        search.setSingleLine(true);
        search.setTextColor(Color.WHITE);
        search.setHintTextColor(Color.GRAY);
        content.addView(search);

        LinearLayout results = new LinearLayout(this);
        results.setOrientation(1);


        button("Add Record", () -> addRecord(table,title));
        button("Back", () -> home());

        content.addView(results);

        search.addTextChangedListener(
            new android.text.TextWatcher() {
                public void beforeTextChanged(
                    CharSequence s,int start,int count,int after) {}

                public void onTextChanged(
                    CharSequence s,int start,int before,int count) {

                    String query = s.toString()
                        .toLowerCase(java.util.Locale.ROOT);

                    for(int i=0;i<results.getChildCount();i++) {
                        android.view.View view =
                            results.getChildAt(i);

                        if(view instanceof TextView) {
                            String value = ((TextView)view)
                                .getText().toString()
                                .toLowerCase(java.util.Locale.ROOT);

                            view.setVisibility(value.contains(query)
                                ? android.view.View.VISIBLE
                                : android.view.View.GONE);
                        }
                    }
                }

                public void afterTextChanged(
                    android.text.Editable e) {}
            });

        try (Cursor cursor = db.getReadableDatabase()
            .query(table,null,
            null,null,null,null,"id DESC")) {

            if (cursor.getCount() == 0) {
                heading("No records yet");
            }

            while (cursor.moveToNext()) {
                TextView item = new TextView(this);

                StringBuilder record = new StringBuilder();

                for(int i=1;i<cursor.getColumnCount();i++) {
                    if(cursor.isNull(i)) continue;

                    String field = cursor.getColumnName(i);
                    String value = cursor.getString(i);

                    if(value.isEmpty()) continue;

                    if(field.endsWith("_at")) {
                        value = java.text.DateFormat
                            .getDateTimeInstance()
                            .format(new java.util.Date(
                                cursor.getLong(i)));
                    }

                    if(field.equals("name")) {
                        record.append(value);
                    } else {
                        record.append("\n")
                            .append(field.replace("_"," "))
                            .append(": ")
                            .append(value);
                    }
                }

                item.setText(record.toString());

                item.setTextColor(Color.WHITE);
                item.setTextSize(17);
                item.setPadding(16,24,16,24);
                final long recordId = cursor.getLong(0);

                item.setBackgroundTintList(
                    android.content.res.ColorStateList
                        .valueOf(PANEL));


android.graphics.drawable.GradientDrawable card =
    new android.graphics.drawable.GradientDrawable();

card.setColor(0xff24252B);
card.setCornerRadius(16);
card.setStroke(1,0xff3A3B42);

item.setBackground(card);


item.setOnClickListener(v -> {
    if(!table.equals("wardrobe")) {
        editSavedRecord(table,title,recordId);
        return;
    }

    String productId = "";

    try (Cursor c = db.getReadableDatabase()
        .query("wardrobe",
            new String[]{"product_id"},
            "id=?",
            new String[]{String.valueOf(recordId)},
            null,null,null)) {

        if(c.moveToFirst() && !c.isNull(0))
            productId = c.getString(0).trim();
    }

    final String pid = productId;

    new AlertDialog.Builder(this)
        .setTitle("Wardrobe Item")
        .setItems(new String[]{
            "View Catalog Product",
            "Edit Saved Item"
        }, (d,w) -> {
            if(w == 0) {
                if(!pid.matches("[0-9]{1,15}")) {
                    new AlertDialog.Builder(this)
                        .setMessage("Add a valid product ID first.")
                        .setPositiveButton("OK",null)
                        .show();
                    return;
                }

                android.content.Intent intent =
                    new android.content.Intent(
                        this,CatalogViewer.class);

                intent.putExtra("product_id",pid);
                startActivity(intent);
            } else {
                editSavedRecord(table,title,recordId);
            }
        }).show();
});



                item.setOnLongClickListener(v -> {
                    new AlertDialog.Builder(this)
                        .setTitle("Delete record?")
                        .setMessage("Remove this saved record?")
                        .setNegativeButton("Cancel",null)
                        .setPositiveButton("Delete",(d,w)->{
                            db.getWritableDatabase().delete(
                                table,"id=?",
                                new String[]{
                                    String.valueOf(recordId)
                                });
                            showRecords(table,title);
                        }).show();

                    return true;
                });

                results.addView(item);
            }
        }
    }


    private EditText recordField(
        LinearLayout form, String hint) {

        EditText field = new EditText(this);
        field.setHint(hint);
        form.addView(field);
        return field;
    }

    private void addRecord(String table, String title) {

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(1);
        form.setPadding(24,16,24,16);

        EditText name = recordField(form,"Name");

        EditText details = recordField(form,
            table.equals("rooms") ? "Outfit worn" :
            table.equals("outfits") ? "Clothing items" :
            table.equals("wardrobe") ? "Clothing category" :
            "Reference");

        EditText product = recordField(form,
            "Product ID (optional)");

        product.setVisibility(table.equals("wardrobe")
            ? android.view.View.VISIBLE
            : android.view.View.GONE);

        Spinner visibility = new Spinner(this);

        visibility.setAdapter(new ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            new String[]{"Public","Private","Unknown"}
        ));

        if(table.equals("rooms"))
            form.addView(visibility);

        new AlertDialog.Builder(this)
            .setTitle("Add personal record")
            .setView(form)
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Save",(d,w)-> {

                String n = name.getText()
                    .toString().trim();

                if(n.isEmpty()) return;

                String info = details.getText()
                    .toString().trim();

                ContentValues values =
                    new ContentValues();

                values.put("name",n);

                if(table.equals("rooms")) {
                    values.put("visibility",
                        visibility.getSelectedItem()
                            .toString());
                    values.put("outfit",info);
                    values.put("visited_at",
                        System.currentTimeMillis());
                }

                if(table.equals("outfits")) {
                    values.put("items",info);
                    values.put("worn_at",
                        System.currentTimeMillis());
                }

                if(table.equals("wardrobe")) {
                    values.put("category",info);
                    values.put("product_id",
                        product.getText().toString());
                }

                if(table.equals("favorites")) {
                    values.put("reference",info);
                }

                db.getWritableDatabase()
                    .insertOrThrow(table,null,values);

                showRecords(table,title);

            }).show();
    }


private void editSavedRecord(
    String table,String title,long id) {

    LinearLayout form = new LinearLayout(this);
    form.setOrientation(1);
    form.setPadding(24,16,24,16);

    java.util.LinkedHashMap<String,EditText> fields =
        new java.util.LinkedHashMap<>();

    try(Cursor c = db.getReadableDatabase().query(
        table,null,"id=?",
        new String[]{String.valueOf(id)},
        null,null,null)) {

        if(!c.moveToFirst()) return;

        for(int i=0;i<c.getColumnCount();i++) {

            String field = c.getColumnName(i);

            if(field.equals("id") ||
               field.endsWith("_at")) continue;

            TextView label = new TextView(this);
            label.setText(field.replace("_"," "));
            label.setTextColor(Color.WHITE);
            form.addView(label);

            EditText input = new EditText(this);
            input.setTextColor(Color.WHITE);
            input.setText(c.isNull(i)?"":c.getString(i));
            form.addView(input);

            fields.put(field,input);
        }
    }

    ScrollView scroll = new ScrollView(this);
    scroll.addView(form);

    AlertDialog dialog = new AlertDialog.Builder(this)
        .setTitle("Edit Saved Record")
        .setView(scroll)
        .setNegativeButton("Cancel",null)
        .setPositiveButton("Save",null)
        .create();

    dialog.show();

    dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        .setOnClickListener(v -> {

        EditText name = fields.get("name");

        if(name != null &&
           name.getText().toString().trim().isEmpty()) {
            name.setError("Name is required");
            return;
        }

        ContentValues values = new ContentValues();

        for(String field : fields.keySet()) {
            values.put(field,fields.get(field)
                .getText().toString().trim());
        }

        db.getWritableDatabase().update(
            table,values,"id=?",
            new String[]{String.valueOf(id)}
        );

        dialog.dismiss();
        showRecords(table,title);
    });
}

private void privacy() {
        content.removeAllViews();

        heading("Privacy Controls");

        button("Delete All Activity Records", () -> {
            new AlertDialog.Builder(this)
                .setTitle("Delete all records?")
                .setMessage("This cannot be undone.")
                .setNegativeButton("Cancel",null)
                .setPositiveButton("Delete",(d,w)-> {
                    for(String table : new String[]{
                        "rooms","outfits","wardrobe","favorites"
                    }) {
                        db.getWritableDatabase()
                            .delete(table,null,null);
                    }
                    home();
                }).show();
        });

        button("Back", () -> home());
    }

    @Override
    protected void onDestroy() {
        db.close();
        super.onDestroy();
    }
}
