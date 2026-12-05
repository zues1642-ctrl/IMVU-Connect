package org.imvuconnect;
import android.app.*; import android.os.*; import android.webkit.*; import android.widget.*; import android.view.*; import android.net.Uri; import android.text.InputType; import org.json.*; import java.net.*; import java.io.*; import java.nio.charset.StandardCharsets;
public class MainActivity extends Activity {
 volatile javax.net.ssl.HttpsURLConnection activeConnection;
 final Object connectionLock=new Object();
 android.content.ClipData sensitiveClip(String text){android.content.ClipData clip=android.content.ClipData.newPlainText("Approved draft",text);if(android.os.Build.VERSION.SDK_INT>=24){android.os.PersistableBundle extras=new android.os.PersistableBundle();extras.putBoolean("android.content.extra.IS_SENSITIVE",true);clip.getDescription().setExtras(extras);}return clip;}
 WebView web; EditText endpoint,key,message; TextView status; Handler h=new Handler(); boolean running=false; volatile int generation=0; String draft="", draftId=""; boolean busy=false;
 boolean allowed(Uri u){return "https".equals(u.getScheme()) && ("www.imvu.com".equals(u.getHost())||"imvu.com".equals(u.getHost())||"secure.imvu.com".equals(u.getHost())) && u.getUserInfo()==null && (u.getPort()==-1||u.getPort()==443);}

 final int BG=0xff0D0B14;
 final int PANEL=0xff1B1728;
 final int PURPLE=0xff8139DC;
 final int WHITE=0xffF5F1FF;
 final int MUTED=0xffAAA0BD;
 final int RED=0xffA52D48;

 LinearLayout pages;
 LinearLayout[] screens=new LinearLayout[4];
 Button[] tabs=new Button[4];
 TextView browserState;

 int dp(int n){
 return Math.round(n*getResources().getDisplayMetrics().density);
 }

 android.graphics.drawable.GradientDrawable shape(int color,int radius){
 android.graphics.drawable.GradientDrawable d=
 new android.graphics.drawable.GradientDrawable();
 d.setColor(color);
 d.setCornerRadius(dp(radius));
 return d;
 }

 LinearLayout column(){
 LinearLayout l=new LinearLayout(this);
 l.setOrientation(LinearLayout.VERTICAL);
 return l;
 }

 TextView label(String text,int size,int color){
 TextView t=new TextView(this);
 t.setText(text);
 t.setTextSize(size);
 t.setTextColor(color);
 t.setPadding(dp(4),dp(8),dp(4),dp(8));
 return t;
 }

 void action(LinearLayout l,String text,int color,Runnable r){
 Button b=new Button(this);
 b.setText(text);
 b.setTextColor(WHITE);
 b.setTextSize(14);
 b.setAllCaps(false);
 b.setBackground(shape(color,12));
 b.setMinHeight(dp(48));
 b.setOnClickListener(v->r.run());
 LinearLayout.LayoutParams lp=
 new LinearLayout.LayoutParams(-1,dp(52));
 lp.setMargins(0,dp(5),0,dp(5));
 l.addView(b,lp);
 }

 void button(LinearLayout l,String text,Runnable r){
 action(l,text,PURPLE,r);
 }

 EditText field(LinearLayout l,String hint){
 EditText e=new EditText(this);
 e.setSaveEnabled(false);
 e.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
 e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
 e.setTextColor(WHITE);
 e.setHintTextColor(MUTED);
 e.setTextSize(14);
 e.setHint(hint);
 e.setPadding(dp(14),dp(12),dp(14),dp(12));
 e.setBackground(shape(PANEL,12));
 LinearLayout.LayoutParams lp=
 new LinearLayout.LayoutParams(-1,-2);
 lp.setMargins(0,dp(6),0,dp(6));
 l.addView(e,lp);
 return e;
 }

 LinearLayout scrollPage(int index){
 LinearLayout page=column();
 ScrollView scroll=new ScrollView(this);
 scroll.setFillViewport(true);
 LinearLayout content=column();
 content.setPadding(dp(16),dp(8),dp(16),dp(16));
 scroll.addView(content);
 page.addView(scroll,new LinearLayout.LayoutParams(-1,-1));
 screens[index]=page;
 pages.addView(page,new LinearLayout.LayoutParams(-1,-1));
 return content;
 }

 void showPage(int index){
 for(int i=0;i<4;i++){
 screens[i].setVisibility(i==index?View.VISIBLE:View.GONE);
 tabs[i].setBackground(shape(i==index?PURPLE:PANEL,12));
 }
 }

 @Override public void onCreate(Bundle b){
 super.onCreate(b);

 getWindow().setStatusBarColor(BG);
 getWindow().setNavigationBarColor(BG);

 LinearLayout root=column();
 root.setBackgroundColor(BG);
 setContentView(root);

 root.setOnApplyWindowInsetsListener((v,insets)->{
 v.setPadding(
 insets.getSystemWindowInsetLeft(),
 insets.getSystemWindowInsetTop(),
 insets.getSystemWindowInsetRight(),
 insets.getSystemWindowInsetBottom());
 return insets.consumeSystemWindowInsets();
 });
 root.requestApplyInsets();

 LinearLayout header=column();
 header.setPadding(dp(16),dp(4),dp(16),dp(4));
 header.addView(label("IMVU Connect",25,WHITE));
 header.addView(label("IMVU  /  Claude Relay",13,MUTED));

 status=label("Offline",13,MUTED);
 header.addView(status);
 root.addView(header);

 pages=column();
 root.addView(pages,new LinearLayout.LayoutParams(-1,0,1));

 LinearLayout home=scrollPage(0);
 home.addView(label("Dashboard",23,WHITE));
 home.addView(label("Recipient: sinx / JustSinx1",14,MUTED));
 home.addView(label("Relay configuration",18,WHITE));

 endpoint=field(home,"HTTPS relay origin");
 endpoint.setSingleLine(true);

 key=field(home,"Phone token");
 key.setInputType(InputType.TYPE_CLASS_TEXT|
 InputType.TYPE_TEXT_VARIATION_PASSWORD);


 button(home,"Start Connector",()->{
     String url = endpoint.getText().toString().trim();
     String token = key.getText().toString().trim();

     if(!url.startsWith("https://") ||
        !token.matches("[a-f0-9]{64}")) {
         status.setText("Invalid relay URL or token");
         return;
     }

     if(android.os.Build.VERSION.SDK_INT >= 33 &&
        checkSelfPermission(
          android.Manifest.permission.POST_NOTIFICATIONS)
          != android.content.pm.PackageManager.PERMISSION_GRANTED) {

         requestPermissions(new String[]{
           android.Manifest.permission.POST_NOTIFICATIONS
         },300);
         status.setText("Allow notifications, then press Start");
         return;
     }

     android.content.Intent service =
         new android.content.Intent(this,RelayService.class);

     service.putExtra("endpoint",url);
     service.putExtra("token",token);

     try {
         startForegroundService(service);
         status.setText("Connector starting");
     } catch(Exception e) {
         status.setText("Unable to start connector");
     }
 });

 action(home,"Stop Connector",PANEL,()->stop(false));

 action(home,"Emergency Disconnect",RED,()->stop(true));

 home.addView(label("Quick access",18,WHITE));
 action(home,"Activity Dashboard",PANEL,()->startActivity(new android.content.Intent(this,ActivityDashboard.class)));
 action(home,"Open IMVU Browser",PANEL,()->showPage(1));
 action(home,"Open Claude Workspace",PANEL,()->showPage(2));

 LinearLayout browser=column();
 screens[1]=browser;
 pages.addView(browser,new LinearLayout.LayoutParams(-1,-1));

 LinearLayout toolbar=new LinearLayout(this);
 String[] controls={"Back","Forward","Reload","Home"};
 for(int i=0;i<controls.length;i++){
 final int n=i;
 Button a=new Button(this);
 a.setText(controls[i]);
 a.setAllCaps(false);
 a.setTextColor(WHITE);
 a.setTextSize(12);
 a.setBackground(shape(PANEL,8));
 LinearLayout.LayoutParams lp=
 new LinearLayout.LayoutParams(0,dp(44),1);
 lp.setMargins(dp(3),dp(3),dp(3),dp(3));
 toolbar.addView(a,lp);
 a.setOnClickListener(v->{
 if(n==0&&web.canGoBack())web.goBack();
 if(n==1&&web.canGoForward())web.goForward();
 if(n==2)web.reload();
 if(n==3)web.loadUrl("https://www.imvu.com/next/");
 });
 }
 browser.addView(toolbar);

 browserState=label("Loading IMVU...",12,MUTED);
 browser.addView(browserState);

 web=new WebView(this);
 web.setBackgroundColor(BG);
 WebSettings ws=web.getSettings();
 ws.setJavaScriptEnabled(true);
 ws.setDomStorageEnabled(true);
 ws.setAllowFileAccess(false);
 ws.setAllowContentAccess(false);
 ws.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
 ws.setJavaScriptCanOpenWindowsAutomatically(false);

 android.webkit.CookieManager.getInstance()
 .setAcceptThirdPartyCookies(web,false);

 WebView.setWebContentsDebuggingEnabled(false);

 web.setWebViewClient(new WebViewClient(){
 @Override public boolean shouldOverrideUrlLoading(
 WebView v,WebResourceRequest r){
 boolean blocked=!allowed(r.getUrl());
 if(blocked&&r.isForMainFrame())
 browserState.setText("Blocked host: "+r.getUrl().getHost());
 return blocked;
 }

 @Override public void onPageStarted(
 WebView v,String url,android.graphics.Bitmap icon){
 browserState.setText("Loading IMVU...");
 }

 @Override public void onPageFinished(WebView v,String url){
 if(browserState.getText().toString().equals("Loading IMVU..."))
 browserState.setText("Page loaded");
 }

 @Override public void onReceivedError(
 WebView v,WebResourceRequest r,WebResourceError e){
 if(r.isForMainFrame())
 browserState.setText("Unable to load IMVU: "+e.getDescription());
 }

 @Override public void onReceivedSslError(
 WebView v,SslErrorHandler handler,android.net.http.SslError e){
 handler.cancel();
 browserState.setText("Secure connection rejected");
 }
 });

 web.setWebChromeClient(new WebChromeClient(){
 @Override public void onPermissionRequest(PermissionRequest r){
 r.deny();
 }
 });

 browser.addView(web,new LinearLayout.LayoutParams(-1,0,1));
 web.loadUrl("https://www.imvu.com/next/");

 LinearLayout claude=scrollPage(2);
 claude.addView(label("Claude Workspace",23,WHITE));
 claude.addView(label("Conversation input",16,MUTED));

 message=field(claude,"Paste selected conversation text here");
 message.setMinLines(5);
 message.setGravity(Gravity.TOP);
 message.setInputType(InputType.TYPE_CLASS_TEXT|
 InputType.TYPE_TEXT_FLAG_MULTI_LINE);

 button(claude,"Share Selected Text",()->{
 if(!RelayService.running){
 status.setText("Connector offline or busy. Try again.");
 return;
 }
 String t=message.getText().toString();
 if(t.trim().isEmpty())return;
 new AlertDialog.Builder(this)
 .setTitle("Share conversation")
 .setMessage("Share this text with relay and Claude?\n"+t)
 .setNegativeButton("Cancel",null)
 .setPositiveButton("Share",(d,w)->{

if(RelayService.running){
    android.content.Intent share =
        new android.content.Intent(
            this,RelayService.class);

    share.setAction("SHARE");
    share.putExtra("text",t);
    startService(share);
}

 else status.setText("Not shared. Try again.");
 }).show();
 });

 action(claude,"Review Latest Draft",PANEL,()->{
 refreshRelay();
 if(draft.isEmpty()){
 new AlertDialog.Builder(this)
 .setMessage("No draft available.")
 .setPositiveButton("OK",null).show();
 return;
 }
 String text=draft;
 final String reviewId=draftId;
 final int reviewGeneration=generation;
 new AlertDialog.Builder(this)
 .setTitle("Draft for sinx / JustSinx1")
 .setMessage(text+"\n\nVerify recipient and send manually in IMVU.")
 .setNegativeButton("Reject",(d,w)->{
 if(RelayService.draftId.equals(reviewId)
        && RelayService.draft.equals(text)){
        RelayService.draft="";
        draft="";
    }
 })
 .setPositiveButton("Approve Copy",(d,w)->{
 if(RelayService.running
        && generation==reviewGeneration
        && RelayService.draftId.equals(reviewId)
        && RelayService.draft.equals(text)){
 ((android.content.ClipboardManager)
 getSystemService(CLIPBOARD_SERVICE))
 .setPrimaryClip(sensitiveClip(text));
 RelayService.draft="";
 draft="";
 }
 }).show();
 });

 claude.addView(label("Messages require manual approval and sending.",13,MUTED));

 LinearLayout settings=scrollPage(3);
 settings.addView(label("Settings",23,WHITE));
 settings.addView(label("Privacy and account controls",15,MUTED));

 action(settings,"Clear IMVU Login",RED,()->{
 new AlertDialog.Builder(this)
 .setTitle("Clear IMVU Login?")
 .setMessage("Remove saved website cookies and local browser data?")
 .setNegativeButton("Cancel",null)
 .setPositiveButton("Clear",(d,w)->{
 stop(true);
 android.webkit.CookieManager.getInstance()
 .removeAllCookies(v->{
 android.webkit.CookieManager.getInstance().flush();
 web.loadUrl("https://www.imvu.com/next/");
 });
 WebStorage.getInstance().deleteAllData();
 web.clearCache(true);
 }).show();
 });

 action(settings,"Emergency Disconnect",RED,()->stop(true));
 settings.addView(label("Screenshots enabled. Keep private tokens and conversations out of shared screenshots.",14,MUTED));
 settings.addView(label("IMVU Connect / UI V2",14,MUTED));

 LinearLayout nav=new LinearLayout(this);
 nav.setPadding(dp(8),dp(6),dp(8),dp(8));
 nav.setBackgroundColor(BG);
 String[] names={"Home","IMVU","Claude","Settings"};

 for(int i=0;i<4;i++){
 final int index=i;
 Button tab=new Button(this);
 tab.setText(names[i]);
 tab.setTextColor(WHITE);
 tab.setTextSize(12);
 tab.setAllCaps(false);
 LinearLayout.LayoutParams lp=
 new LinearLayout.LayoutParams(0,dp(48),1);
 lp.setMargins(dp(3),0,dp(3),0);
 nav.addView(tab,lp);
 tabs[i]=tab;
 tab.setOnClickListener(v->showPage(index));
 }
 root.addView(nav);
 showPage(0);
 }
 void stop(boolean emergency){
 stopService(new android.content.Intent(
     this,RelayService.class));
running=false;generation++;synchronized(connectionLock){if(activeConnection!=null){activeConnection.disconnect();activeConnection=null;}}busy=false;h.removeCallbacksAndMessages(null);draft="";draftId="";status.setText("Offline");android.webkit.CookieManager.getInstance().flush();if(emergency){key.setText("");message.setText("");web.stopLoading();web.loadUrl("about:blank");}}
 private final Runnable relayRefresh = new Runnable() {
     @Override
     public void run() {
         refreshRelay();
         h.postDelayed(this,1000);
     }
 };

 private void refreshRelay() {
     running = RelayService.running;
     status.setText(RelayService.status);

     if(!RelayService.draftId.equals(draftId)) {
         draftId = RelayService.draftId;
         draft = RelayService.draft;
     }
 }

 @Override
 protected void onResume() {
     super.onResume();
     h.removeCallbacks(relayRefresh);
     h.post(relayRefresh);
 }

 @Override
 protected void onStop() {
     h.removeCallbacks(relayRefresh);
     super.onStop();
 }

 @Override
 protected void onDestroy() {
     h.removeCallbacks(relayRefresh);
     super.onDestroy();
 }

}
