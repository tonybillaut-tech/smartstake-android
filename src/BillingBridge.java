package com.tonybillaut.smartstake;

import android.app.Activity;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.Toast;
import com.android.billingclient.api.*;
import java.util.Collections;
import java.util.List;

public class BillingBridge implements PurchasesUpdatedListener {
    private final Activity activity;
    private final WebView webView;
    private final BillingClient billingClient;
    private String pendingProduct = "vip_pro";

    public BillingBridge(Activity activity, WebView webView) {
        this.activity = activity;
        this.webView = webView;
        this.billingClient = BillingClient.newBuilder(activity)
            .setListener(this)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .build();
        connect();
    }

    private void connect() {
        billingClient.startConnection(new BillingClientStateListener() {
            @Override public void onBillingSetupFinished(BillingResult r) {}
            @Override public void onBillingServiceDisconnected() {}
        });
    }

    @JavascriptInterface
    public void buy(String productId, String basePlanId) {
        this.pendingProduct = productId;
        if (!billingClient.isReady()) {
            connect();
            activity.runOnUiThread(() -> Toast.makeText(activity, "Connexion Google Play en cours...", Toast.LENGTH_SHORT).show());
            return;
        }
        QueryProductDetailsParams.Product prod = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(productId)
            .setProductType(BillingClient.ProductType.SUBS)
            .build();
        QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
            .setProductList(Collections.singletonList(prod))
            .build();
        billingClient.queryProductDetailsAsync(params, (result, detailsResult) -> {
            List<ProductDetails> list = detailsResult != null ? detailsResult.getProductDetailsList() : Collections.emptyList();
            if (result.getResponseCode() != BillingClient.BillingResponseCode.OK || list.isEmpty()) {
                activity.runOnUiThread(() -> Toast.makeText(activity, "Offre Google Play indisponible (" + productId + ")", Toast.LENGTH_SHORT).show());
                return;
            }
            ProductDetails pd = list.get(0);
            List<ProductDetails.SubscriptionOfferDetails> offers = pd.getSubscriptionOfferDetails();
            if (offers == null || offers.isEmpty()) return;
            String token = offers.get(0).getOfferToken();
            for (ProductDetails.SubscriptionOfferDetails o : offers) {
                if (basePlanId != null && basePlanId.equals(o.getBasePlanId())) {
                    token = o.getOfferToken();
                    break;
                }
            }
            BillingFlowParams.ProductDetailsParams pdParams = BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(pd)
                .setOfferToken(token)
                .build();
            BillingFlowParams flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(Collections.singletonList(pdParams))
                .build();
            activity.runOnUiThread(() -> billingClient.launchBillingFlow(activity, flowParams));
        });
    }

    @Override
    public void onPurchasesUpdated(BillingResult result, List<Purchase> purchases) {
        if (result.getResponseCode() == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (Purchase p : purchases) {
                if (p.getPurchaseState() == Purchase.PurchaseState.PURCHASED) {
                    if (!p.isAcknowledged()) {
                        AcknowledgePurchaseParams ack = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.getPurchaseToken()).build();
                        billingClient.acknowledgePurchase(ack, r -> {});
                    }
                    String tier = pendingProduct.contains("oracle") ? "oracle" : "pro";
                    activity.runOnUiThread(() -> {
                        Toast.makeText(activity, "Abonnement " + tier.toUpperCase() + " activé !", Toast.LENGTH_LONG).show();
                        webView.evaluateJavascript("window.location.href = window.location.pathname + '?platform=android&gp_tier=" + tier + "';", null);
                    });
                }
            }
        }
    }
}
