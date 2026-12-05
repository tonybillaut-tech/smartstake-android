package com.tonybillaut.smartstake;

import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import com.getcapacitor.BridgeActivity;
import com.getcapacitor.BridgeWebViewClient;

public class MainActivity extends BridgeActivity {
    private BillingBridge billingBridge;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (this.bridge != null && this.bridge.getWebView() != null) {
            WebView wv = this.bridge.getWebView();
            billingBridge = new BillingBridge(this, wv);
            wv.addJavascriptInterface(billingBridge, "AndroidBilling");
            this.bridge.setWebViewClient(new BridgeWebViewClient(this.bridge) {
                @Override
                public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                    Uri uri = request.getUrl();
                    if (uri != null && uri.getQueryParameter("gp_buy") != null) {
                        String[] parts = uri.getQueryParameter("gp_buy").split(":");
                        if (parts.length == 2) {
                            billingBridge.buy(parts[0], parts[1]);
                        }
                        return true;
                    }
                    return super.shouldOverrideUrlLoading(view, request);
                }
            });
        }
    }
}
