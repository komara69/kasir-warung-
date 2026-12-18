package id.kasirwarung.app;

import android.annotation.SuppressLint;
import android.app.DownloadManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.JavascriptInterface;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.splashscreen.SplashScreen;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends AppCompatActivity {

    public static final String PRIMARY_DOMAIN = "https://kasirwarung-id.netlify.app/";
    public static final String BASE_URL = "https://kasirwarung-id.netlify.app/";
    public static final String KASIR_URL = BASE_URL;
    public static final String TENTANG_URL = BASE_URL;

    private WebView webView;
    private SwipeRefreshLayout swipeRefresh;
    private LinearProgressIndicator progressBar;
    private LinearLayout offlineView;
    private TextView tvPageTitle;
    private TextView tvPageSubtitle;
    private BottomNavigationView bottomNav;

    private ValueCallback<Uri[]> filePathCallback;
    private boolean hasLoadError = false;

    private final ActivityResultLauncher<Intent> fileChooserLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (filePathCallback == null) return;
                Uri[] results = null;
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    if (data.getClipData() != null) {
                        int count = data.getClipData().getItemCount();
                        results = new Uri[count];
                        for (int i = 0; i < count; i++) {
                            results[i] = data.getClipData().getItemAt(i).getUri();
                        }
                    } else if (data.getData() != null) {
                        results = new Uri[]{data.getData()};
                    }
                }
                filePathCallback.onReceiveValue(results);
                filePathCallback = null;
            });

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        webView = findViewById(R.id.web_view);
        swipeRefresh = findViewById(R.id.swipe_refresh);
        progressBar = findViewById(R.id.progress_bar);
        offlineView = findViewById(R.id.offline_view);
        tvPageTitle = findViewById(R.id.tv_page_title);
        tvPageSubtitle = findViewById(R.id.tv_page_subtitle);
        bottomNav = findViewById(R.id.bottom_nav);

        ImageButton btnShare = findViewById(R.id.btn_share);
        ImageButton btnReload = findViewById(R.id.btn_reload);
        Button btnRetry = findViewById(R.id.btn_retry);

        swipeRefresh.setColorSchemeResources(R.color.teal_primary, R.color.green_brand);
        swipeRefresh.setOnRefreshListener(() -> {
            hasLoadError = false;
            webView.reload();
        });

        btnReload.setOnClickListener(v -> {
            hasLoadError = false;
            webView.reload();
        });

        btnRetry.setOnClickListener(v -> {
            hasLoadError = false;
            showOffline(false);
            webView.loadUrl(webView.getUrl() != null ? webView.getUrl() : BASE_URL);
        });

        btnShare.setOnClickListener(v -> {
            String currentUrl = webView.getUrl();
            String shareBody = getString(R.string.share_text) + (currentUrl != null ? "\n" + currentUrl : "");
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_TEXT, shareBody);
            startActivity(Intent.createChooser(shareIntent, getString(R.string.action_share)));
        });

        setupBottomNav();
        setupWebView();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (offlineView.getVisibility() == View.VISIBLE) {
                    finish();
                } else if (webView.canGoBack()) {
                    webView.goBack();
                } else {
                    finish();
                }
            }
        });

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            webView.loadUrl(BASE_URL);
        }
    }

    private boolean isTrustedHost(String host) {
        return "kasirwarung-id.netlify.app".equalsIgnoreCase(host);
    }

    private String getCurrentOrigin() {
        String current = webView.getUrl();
        if (current != null) {
            Uri uri = Uri.parse(current);
            String host = uri.getHost();
            if ("kasirwarung-id.netlify.app".equalsIgnoreCase(host)) {
                return PRIMARY_DOMAIN;
            }
        }
        return BASE_URL;
    }

    private void setupBottomNav() {
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            hasLoadError = false;
            showOffline(false);
            String origin = getCurrentOrigin();
            if (id == R.id.nav_kalkulator) {
                webView.loadUrl(origin);
                return true;
            } else if (id == R.id.nav_kasir) {
                webView.loadUrl(origin + "kasir.html");
                return true;
            } else if (id == R.id.nav_tentang) {
                webView.loadUrl(origin + "tentang.html");
                return true;
            }
            return false;
        });
    }

    private void syncBottomNavWithUrl(String url) {
        if (url == null) return;
        bottomNav.setOnItemSelectedListener(null);
        if (url.contains("kasir.html")) {
            bottomNav.setSelectedItemId(R.id.nav_kasir);
            tvPageTitle.setText(getString(R.string.app_name));
            tvPageSubtitle.setText("Kasir UMKM • Offline");
        } else if (url.contains("tentang.html")) {
            bottomNav.setSelectedItemId(R.id.nav_tentang);
            tvPageTitle.setText(getString(R.string.app_name));
            tvPageSubtitle.setText("Informasi Aplikasi");
        } else {
            bottomNav.setSelectedItemId(R.id.nav_kalkulator);
            tvPageTitle.setText(getString(R.string.app_name));
            tvPageSubtitle.setText("Kalkulator & Kasir UMKM");
        }
        setupBottomNav();
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setAllowFileAccess(true);

        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);

        webView.addJavascriptInterface(new BlobExportBridge(), "AndroidExportBridge");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String url = uri.toString();
                String host = uri.getHost() != null ? uri.getHost().toLowerCase() : "";
                String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase() : "";

                if (url.startsWith("https://wa.me") || url.contains("whatsapp.com") || url.startsWith("mailto:") || url.startsWith("tel:")) {
                    try {
                        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                        startActivity(intent);
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "Tidak ada aplikasi pendukung terpasang.", Toast.LENGTH_SHORT).show();
                    }
                    return true;
                }

                if ("https".equals(scheme) && isTrustedHost(host)) {
                    hasLoadError = false;
                    return false;
                }

                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (Exception ignored) {
                }
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                hasLoadError = false;
                showOffline(false);
                progressBar.setVisibility(View.VISIBLE);
                syncBottomNavWithUrl(url);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                swipeRefresh.setRefreshing(false);
                progressBar.setVisibility(View.GONE);
                if (!hasLoadError) {
                    showOffline(false);
                }
                syncBottomNavWithUrl(url);
                injectBlobDownloadInterceptor();
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request.isForMainFrame()) {
                    hasLoadError = true;
                    swipeRefresh.setRefreshing(false);
                    progressBar.setVisibility(View.GONE);
                    showOffline(true);
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progressBar.setProgress(newProgress);
                if (newProgress >= 100) {
                    progressBar.setVisibility(View.GONE);
                }
            }

            @Override
            public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> filePathCallback, FileChooserParams fileChooserParams) {
                if (MainActivity.this.filePathCallback != null) {
                    MainActivity.this.filePathCallback.onReceiveValue(null);
                }
                MainActivity.this.filePathCallback = filePathCallback;
                Intent intent = fileChooserParams.createIntent();
                try {
                    fileChooserLauncher.launch(intent);
                } catch (Exception e) {
                    MainActivity.this.filePathCallback = null;
                    Toast.makeText(MainActivity.this, "Pemilih file tidak tersedia.", Toast.LENGTH_SHORT).show();
                    return false;
                }
                return true;
            }
        });

        webView.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition, String mimetype, long contentLength) {
                String fileName = URLUtil.guessFileName(url, contentDisposition, mimetype);
                if (url.startsWith("blob:")) {
                    fetchBlobViaJs(url, fileName, mimetype);
                    return;
                }
                if (url.startsWith("data:")) {
                    saveDataUrlToDownloads(url, fileName, mimetype);
                    return;
                }
                try {
                    DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
                    req.setMimeType(mimetype);
                    req.addRequestHeader("User-Agent", userAgent);
                    String cookies = CookieManager.getInstance().getCookie(url);
                    if (cookies != null && !cookies.isEmpty()) {
                        req.addRequestHeader("Cookie", cookies);
                    }
                    String currentPage = webView.getUrl();
                    if (currentPage != null) req.addRequestHeader("Referer", currentPage);
                    req.setTitle(fileName);
                    req.setDescription("Mengunduh file dari Kasir Warung");
                    req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
                    DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                    if (dm != null) {
                        dm.enqueue(req);
                        Toast.makeText(MainActivity.this, "Menyimpan ke Download: " + fileName, Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Gagal mengunduh file.", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void injectBlobDownloadInterceptor() {
        String js = "(function(){" +
                "if(window.__kbBlobHooked)return;window.__kbBlobHooked=true;" +
                "const origClick=HTMLAnchorElement.prototype.click;" +
                "HTMLAnchorElement.prototype.click=function(){" +
                "if(this.href&&this.href.startsWith('blob:')&&this.download){" +
                "const fname=this.download;" +
                "fetch(this.href).then(r=>r.blob()).then(b=>{" +
                "const rd=new FileReader();" +
                "rd.onloadend=()=>window.AndroidExportBridge.saveBase64File(rd.result,fname,b.type||'application/octet-stream');" +
                "rd.readAsDataURL(b);" +
                "});return;}" +
                "return origClick.apply(this,arguments);};})();";
        webView.evaluateJavascript(js, null);
    }

    private void fetchBlobViaJs(String blobUrl, String fileName, String mimeType) {
        String safeUrl = JSONObject.quote(blobUrl);
        String safeName = JSONObject.quote(sanitizeFileName(fileName));
        String safeMime = JSONObject.quote(mimeType != null ? mimeType : "application/octet-stream");
        String js = "fetch(" + safeUrl + ").then(r=>{if(!r.ok)throw new Error('Download gagal');return r.blob()}).then(b=>{" +
                "const rd=new FileReader();" +
                "rd.onloadend=()=>window.AndroidExportBridge.saveBase64File(rd.result," + safeName + "," + safeMime + ");" +
                "rd.readAsDataURL(b);}).catch(()=>{});";
        webView.evaluateJavascript(js, null);
    }

    private String sanitizeFileName(String fileName) {
        String name = fileName == null ? "unduhan" : fileName;
        name = name.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        if (name.isEmpty() || ".".equals(name) || "..".equals(name)) return "unduhan";
        return name;
    }

    private void saveDataUrlToDownloads(String dataUrl, String fileName, String mimeType) {
        try {
            int commaIndex = dataUrl.indexOf(',');
            if (commaIndex == -1) return;
            String meta = dataUrl.substring(0, commaIndex);
            String payload = dataUrl.substring(commaIndex + 1);
            byte[] bytes = meta.contains(";base64")
                    ? Base64.decode(payload, Base64.DEFAULT)
                    : Uri.decode(payload).getBytes(StandardCharsets.UTF_8);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, sanitizeFileName(fileName));
                values.put(MediaStore.Downloads.MIME_TYPE, mimeType != null ? mimeType : "application/octet-stream");
                values.put(MediaStore.MediaColumns.IS_PENDING, 1);
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/KasirWarung");
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                    try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                        if (os != null) os.write(bytes);
                    }
                    ContentValues completed = new ContentValues();
                    completed.put(MediaStore.MediaColumns.IS_PENDING, 0);
                    getContentResolver().update(uri, completed, null, null);
                    Toast.makeText(this, "Tersimpan di Download/KasirWarung/" + sanitizeFileName(fileName), Toast.LENGTH_LONG).show();
                }
            } else {
                File exportDir = new File(getCacheDir(), "exports");
                if (!exportDir.exists()) exportDir.mkdirs();
                File outFile = new File(exportDir, sanitizeFileName(fileName));
                try (FileOutputStream fos = new FileOutputStream(outFile)) {
                    fos.write(bytes);
                }
                Uri shareUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", outFile);
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType(mimeType != null ? mimeType : "*/*");
                share.putExtra(Intent.EXTRA_STREAM, shareUri);
                share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(share, "Simpan atau Bagikan " + fileName));
            }
        } catch (Exception e) {
            Toast.makeText(this, "Gagal menyimpan file ekspor.", Toast.LENGTH_SHORT).show();
        }
    }

    private class BlobExportBridge {
        @JavascriptInterface
        public void saveBase64File(String dataUrl, String fileName, String mimeType) {
            runOnUiThread(() -> saveDataUrlToDownloads(dataUrl, fileName, mimeType));
        }
    }

    private void showOffline(boolean offline) {
        offlineView.setVisibility(offline ? View.VISIBLE : View.GONE);
        swipeRefresh.setVisibility(offline ? View.GONE : View.VISIBLE);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        webView.saveState(outState);
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }
}
