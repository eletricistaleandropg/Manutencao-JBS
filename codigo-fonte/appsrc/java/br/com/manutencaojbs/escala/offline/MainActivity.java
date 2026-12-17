package br.com.manutencaojbs.escala.offline;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Build;
import android.content.Intent;
import android.content.ClipData;
import android.content.SharedPreferences;
import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.print.PrintManager;
import android.view.View;
import android.webkit.*;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;
import android.view.Gravity;
import android.widget.Toast;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;

public class MainActivity extends Activity {
    private static final String HOME = "https://appassets.androidplatform.net/assets/index.html";
    private static final String VERSION = "2.1";
    private static final String CONFIG = "escala2x2-exemplo2-v1";
    private static final String APPEARANCE = "escala-jbs-aparencia-v1";
    private static final String CALENDAR_TEAM = "escala-jbs-calendar-team-v1";
    private WebView web;
    private SharedPreferences prefs;
    private boolean checking;
    private boolean manualRequested;
    private boolean automaticallyNotified;
    private volatile String updateUrl = "";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("escala-jbs-preferencias", Context.MODE_PRIVATE);
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(8,22,41));
        WebView.setWebContentsDebuggingEnabled(false);
        WebSettings settings = web.getSettings();
        // Padroniza o tamanho CSS do texto com o PWA original.
        settings.setTextZoom(100);
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        // Every WebView request is served from packaged assets or blocked below.
        settings.setBlockNetworkLoads(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSupportMultipleWindows(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        if (Build.VERSION.SDK_INT >= 33) settings.setAlgorithmicDarkeningAllowed(false);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                return !HOME.equals(req.getUrl().toString());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
                return !HOME.equals(url);
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
                String url = req.getUrl().toString();
                if (HOME.equals(url)) {
                    try { return new WebResourceResponse("text/html","UTF-8",getAssets().open("index.html")); }
                    catch (java.io.IOException e) { return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0])); }
                }
                if (url.startsWith("data:")) return null;
                return new WebResourceResponse("text/plain","UTF-8",403,"Blocked",java.util.Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
            }
            @Override public boolean onRenderProcessGone(WebView failed, RenderProcessGoneDetail detail) {
                // A WebView provider failure must not destroy saved settings.
                LinearLayout fallback = new LinearLayout(MainActivity.this);
                fallback.setOrientation(LinearLayout.VERTICAL);
                fallback.setGravity(Gravity.CENTER);
                fallback.setPadding(32,32,32,32);
                fallback.setBackgroundColor(Color.rgb(8,22,41));
                TextView title = new TextView(MainActivity.this);
                title.setText("Não foi possível abrir a tela. Suas configurações continuam salvas.");
                title.setTextColor(Color.WHITE); title.setTextSize(17); title.setGravity(Gravity.CENTER);
                Button retry = new Button(MainActivity.this); retry.setText("Tentar novamente");
                retry.setOnClickListener(v -> recreate());
                fallback.addView(title); fallback.addView(retry);
                setContentView(fallback);
                failed.destroy(); web=null;
                return true;
            }
        });
        Bridge bridge = new Bridge();
        web.addJavascriptInterface(bridge, "AndroidApp");
        web.addJavascriptInterface(new ShareBridge(), "AndroidShare");
        setContentView(web);
        web.loadUrl(HOME);
    }

    private boolean allowed(String key) { return CONFIG.equals(key) || APPEARANCE.equals(key) || CALENDAR_TEAM.equals(key); }

    public final class Bridge {
        @JavascriptInterface public String getPreference(String key) {
            return allowed(key) ? prefs.getString(key,null) : null;
        }
        @JavascriptInterface public boolean setPreference(String key, String value) {
            if (!allowed(key) || value == null || value.length() > 65536) return false;
            if (CALENDAR_TEAM.equals(key) && !value.matches("all|[0-3]")) return false;
            return prefs.edit().putString(key,value).commit();
        }
        @JavascriptInterface public void print() {
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || web==null) return;
                try {
                    PrintManager manager = (PrintManager)getSystemService(Context.PRINT_SERVICE);
                    manager.print("Escala JBS", web.createPrintDocumentAdapter("Escala JBS"), null);
                } catch(Exception e) {
                    Toast.makeText(MainActivity.this,"Não foi possível abrir a impressão.",Toast.LENGTH_LONG).show();
                }
            });
        }
        @JavascriptInterface public void appearance(boolean light) {
            runOnUiThread(() -> {
                int bar = Color.parseColor(light ? "#F2F7FB" : "#0B1220");
                getWindow().setStatusBarColor(bar);
                getWindow().setNavigationBarColor(bar);
                int flags = getWindow().getDecorView().getSystemUiVisibility();
                int mask = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                getWindow().getDecorView().setSystemUiVisibility(light ? flags|mask : flags&~mask);
            });
        }
        @JavascriptInterface public void checkUpdates(boolean automatic) {
            synchronized (MainActivity.this) {
                if (!automatic) manualRequested=true;
                if (checking) return;
                checking=true;
            }
            new Thread(() -> {
                UpdateCatalog.Result result;
                try {
                    HttpsURLConnection c=(HttpsURLConnection)new URL(UpdateCatalog.API).openConnection();
                    c.setRequestProperty("Accept","application/vnd.github+json");
                    c.setRequestProperty("User-Agent","Escala-JBS-Android/"+VERSION);
                    c.setConnectTimeout(10000);
                    c.setReadTimeout(10000);
                    c.setInstanceFollowRedirects(false);
                    try {
                        int status=c.getResponseCode();
                        if(status==404)result=new UpdateCatalog.Result("O catálogo de atualizações APK não foi encontrado. Tente novamente mais tarde.","");
                        else if(status!=200)result=UpdateCatalog.responseError(status);
                        else {
                            String body;
                            try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                                byte[] b=new byte[4096];int n,count=0;
                                while((n=in.read(b))!=-1){
                                    count+=n;
                                    if(count>2097152)throw new java.io.IOException("Resposta grande");
                                    out.write(b,0,n);
                                }
                                body=out.toString("UTF-8");
                            }
                            result=UpdateCatalog.fromJson(body,VERSION);
                        }
                    } finally {c.disconnect();}
                } catch(JSONException e) {
                    result=new UpdateCatalog.Result("O catálogo de atualizações não pôde ser lido. Tente novamente mais tarde.","");
                } catch(Exception e) {
                    result=new UpdateCatalog.Result("Não foi possível conectar ao servidor de atualizações. Verifique sua conexão e tente novamente.","");
                }
                final UpdateCatalog.Result answer=result;
                runOnUiThread(() -> {
                    final boolean isAutomatic;
                    synchronized(MainActivity.this){
                        isAutomatic=!manualRequested;
                        manualRequested=false;
                        checking=false;
                    }
                    if(isFinishing()||isDestroyed()||web==null)return;
                    updateUrl=answer.url;
                    web.evaluateJavascript("window.onAndroidUpdateResult("+JSONObject.quote(answer.message)+","+answer.hasUpdate()+","+isAutomatic+")",null);
                    if(isAutomatic&&answer.hasUpdate()&&!automaticallyNotified){
                        automaticallyNotified=true;
                        new AlertDialog.Builder(MainActivity.this)
                            .setTitle("Atualização Escala JBS")
                            .setMessage(answer.message+" Suas configurações serão mantidas ao atualizar sem desinstalar.")
                            .setNegativeButton("Agora não",null)
                            .setPositiveButton("Baixar atualização",(dialog,which)->openUpdate())
                            .show();
                    }
                });
            },"escala-update").start();
        }
        @JavascriptInterface public void openUpdate() {
            final String url=updateUrl;
            if(url.isEmpty())return;
            runOnUiThread(() -> {
                if(isFinishing()||isDestroyed())return;
                try {startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}
                catch(Exception e){Toast.makeText(MainActivity.this,"Não foi possível abrir o link.",Toast.LENGTH_LONG).show();}
            });
        }
    }

    public final class ShareBridge {
        @JavascriptInterface public void shareApk() {
            runOnUiThread(() -> {
                try {
                    Uri uri = ApkShareProvider.APK_URI;
                    Intent send = new Intent(Intent.ACTION_SEND);
                    send.setType(ApkShareProvider.APK_MIME);
                    send.putExtra(Intent.EXTRA_STREAM,uri);
                    send.setClipData(ClipData.newRawUri("Escala JBS APK",uri));
                    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    Intent chooser=Intent.createChooser(send,"Compartilhar Escala JBS");
                    chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(chooser);
                } catch(Exception e) {
                    Toast.makeText(MainActivity.this,"Não foi possível compartilhar o APK.",Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    @Override protected void onDestroy() {
        if(web!=null) { web.removeJavascriptInterface("AndroidApp");web.removeJavascriptInterface("AndroidShare");web.destroy(); }
        super.onDestroy();
    }
}
