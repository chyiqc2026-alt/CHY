
package com.chy.webapp;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private static final String TARGET_URL =
        "https://script.google.com/macros/s/AKfycbzI3PW3wA6RMGuSfcl7eGEgEtiN0sVyugn-qJXrQ_D5oAU9pLOQSqgLV61i2e-8HkG9/exec";

    private static final int FILE_CHOOSER_REQUEST_CODE = 1001;
    private static final int CAMERA_PERMISSION_REQUEST_CODE = 1002;

    private WebView webView;
    private ValueCallback<Uri[]> filePathCallback;
    private PermissionRequest pendingPermissionRequest;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.removeAllCookies(null);
        cookieManager.flush();

        webView = new WebView(this);
        setContentView(webView);

        webView.clearCache(true);
        webView.clearHistory();

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        settings.setMixedContentMode(
            WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        );

        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(
                WebView view, String url) {
                view.loadUrl(url);
                return true;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {

            // XU LY YEU CAU CAMERA TU WEBVIEW
            @Override
            public void onPermissionRequest(
                PermissionRequest request) {

                runOnUiThread(() -> handleCameraPermission(request));
            }

            @Override
            public void onPermissionRequestCanceled(
                PermissionRequest request) {

                if (pendingPermissionRequest == request) {
                    pendingPermissionRequest = null;
                }
            }

            // GIU CHUC NANG CHON FILE / TAI ANH
            @Override
            public boolean onShowFileChooser(
                WebView webView,
                ValueCallback<Uri[]> callback,
                FileChooserParams fileChooserParams) {

                if (MainActivity.this.filePathCallback != null) {
                    MainActivity.this.filePathCallback
                        .onReceiveValue(null);
                }

                MainActivity.this.filePathCallback = callback;

                Intent intent = fileChooserParams.createIntent();

                try {
                    startActivityForResult(
                        intent, FILE_CHOOSER_REQUEST_CODE
                    );
                } catch (Exception e) {
                    MainActivity.this.filePathCallback = null;
                    callback.onReceiveValue(null);
                    return false;
                }

                return true;
            }
        });

        webView.loadUrl(TARGET_URL);
    }

    // KIEM TRA VA XIN QUYEN CAMERA
    private void handleCameraPermission(PermissionRequest request) {

        Uri origin = request.getOrigin();

        String scheme = origin.getScheme();
        String host = origin.getHost();

        // Chi cho phep website HTTPS cua Google
        if (!"https".equalsIgnoreCase(scheme)
                || !isTrustedGoogleHost(host)) {
            request.deny();
            return;
        }

        List<String> resources = new ArrayList<>();

        for (String resource : request.getResources()) {
            if (PermissionRequest.RESOURCE_VIDEO_CAPTURE
                    .equals(resource)) {
                resources.add(resource);
            }
        }

        if (resources.isEmpty()) {
            request.deny();
            return;
        }

        // Neu Android da co quyen camera
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M
                || checkSelfPermission(
                    android.Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED) {

            request.grant(resources.toArray(new String[0]));
            return;
        }

        if (pendingPermissionRequest != null) {
            pendingPermissionRequest.deny();
        }

        pendingPermissionRequest = request;

        // Hien thi hop thoai xin phep camera Android
        requestPermissions(
            new String[]{
                android.Manifest.permission.CAMERA
            },
            CAMERA_PERMISSION_REQUEST_CODE
        );
    }

    // XAC MINH TEN MIEN GOOGLE
    private boolean isTrustedGoogleHost(String host) {

        if (host == null) return false;

        String value = host.toLowerCase();

        return value.equals("google.com")
            || value.endsWith(".google.com")
            || value.equals("googleusercontent.com")
            || value.endsWith(".googleusercontent.com");
    }

    // NHAN KET QUA CAP QUYEN CAMERA
    @Override
    public void onRequestPermissionsResult(
        int requestCode,
        String[] permissions,
        int[] grantResults) {

        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        );

        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {

            PermissionRequest request = pendingPermissionRequest;
            pendingPermissionRequest = null;

            if (request == null) return;

            boolean granted = grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED;

            if (granted) {
                request.grant(new String[]{
                    PermissionRequest.RESOURCE_VIDEO_CAPTURE
                });
            } else {
                request.deny();
            }
        }
    }

    // GIU CHUC NANG CHON FILE
    @Override
    protected void onActivityResult(
        int requestCode, int resultCode, Intent data) {

        if (requestCode == FILE_CHOOSER_REQUEST_CODE) {

            if (filePathCallback == null) return;

            Uri[] results =
                WebChromeClient.FileChooserParams.parseResult(
                    resultCode, data
                );

            filePathCallback.onReceiveValue(results);
            filePathCallback = null;

        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    // NUT BACK
    @Override
    public void onBackPressed() {

        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {

        if (pendingPermissionRequest != null) {
            pendingPermissionRequest.deny();
            pendingPermissionRequest = null;
        }

        if (webView != null) {
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }
}
