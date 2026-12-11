package com.shatteredpixel.shatteredpixeldungeon.android;

import android.app.Activity;

import androidx.annotation.NonNull;

import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryProductDetailsResult;
import com.android.billingclient.api.QueryPurchasesParams;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.PlatformAccounts;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.MasterKeyBilling;
import com.watabou.noosa.Game;

import java.util.ArrayList;
import java.util.List;

/**
 * Non-consumable Master Key. The product id is whatever
 * {@code GET /v1/entitlements/master-key} returned. This client does not
 * consume the purchase. It acknowledges after Play reports PURCHASED so a
 * failed server ack cannot refund the player; the server still verifies.
 */
public final class PlayMasterKeyBilling implements MasterKeyBilling, PurchasesUpdatedListener {

	private final Activity activity;
	private BillingClient client;
	private boolean ready;
	private TokenCallback pending;
	private String pendingProductId;

	private PlayMasterKeyBilling(Activity activity) {
		this.activity = activity;
		client = BillingClient.newBuilder(activity)
				.setListener(this)
				.enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
				.enableAutoServiceReconnection()
				.build();
		client.startConnection(new BillingClientStateListener() {
			@Override
			public void onBillingSetupFinished(@NonNull BillingResult billingResult) {
				ready = billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK;
			}

			@Override
			public void onBillingServiceDisconnected() {
				ready = false;
			}
		});
	}

	public static void install(Activity activity) {
		try {
			PlatformAccounts.masterKeyBilling = new PlayMasterKeyBilling(activity);
		} catch (Throwable ignored) {
			PlatformAccounts.masterKeyBilling = null;
		}
	}

	@Override
	public boolean available() {
		return client != null;
	}

	@Override
	public void formattedPrice(String productId, PriceCallback callback) {
		query(productId, (details, error) -> {
			if (details == null || details.getOneTimePurchaseOfferDetails() == null) {
				callback.onPrice("");
				return;
			}
			String price = details.getOneTimePurchaseOfferDetails().getFormattedPrice();
			callback.onPrice(price != null ? price : "");
		});
	}

	@Override
	public void purchase(String productId, TokenCallback callback) {
		query(productId, (details, error) -> {
			if (details == null) {
				callback.onUnavailable(error != null ? error : "product_unavailable");
				return;
			}
			pending = callback;
			pendingProductId = productId;
			List<BillingFlowParams.ProductDetailsParams> params = new ArrayList<>();
			params.add(BillingFlowParams.ProductDetailsParams.newBuilder()
					.setProductDetails(details)
					.build());
			BillingResult result = client.launchBillingFlow(activity,
					BillingFlowParams.newBuilder().setProductDetailsParamsList(params).build());
			if (result.getResponseCode() == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
				pending = null;
				restore(productId, callback);
				return;
			}
			if (result.getResponseCode() != BillingClient.BillingResponseCode.OK) {
				pending = null;
				callback.onUnavailable(result.getDebugMessage());
			}
		});
	}

	@Override
	public void restore(String productId, TokenCallback callback) {
		if (client == null || !client.isReady()) {
			callback.onUnavailable("billing_not_ready");
			return;
		}
		client.queryPurchasesAsync(
				QueryPurchasesParams.newBuilder()
						.setProductType(BillingClient.ProductType.INAPP)
						.build(),
				(billingResult, purchases) -> deliverOwned(productId, purchases, callback));
	}

	@Override
	public void onPurchasesUpdated(@NonNull BillingResult billingResult, List<Purchase> purchases) {
		TokenCallback callback = pending;
		pending = null;
		if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.USER_CANCELED) {
			if (callback != null) {
				Game.runOnRenderThread(callback::onCanceled);
			}
			return;
		}
		if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
			if (callback != null) {
				restore(pendingProductId, callback);
			}
			return;
		}
		if (billingResult.getResponseCode() != BillingClient.BillingResponseCode.OK || purchases == null) {
			if (callback != null) {
				String message = billingResult.getDebugMessage();
				Game.runOnRenderThread(() -> callback.onUnavailable(message != null ? message : "purchase_failed"));
			}
			return;
		}
		deliverOwned(pendingProductId, purchases, callback);
	}

	private void deliverOwned(String productId, List<Purchase> purchases, TokenCallback callback) {
		if (callback == null) {
			return;
		}
		if (purchases != null) {
			for (int i = 0; i < purchases.size(); i++) {
				Purchase purchase = purchases.get(i);
				if (productId != null && !purchase.getProducts().contains(productId)) {
					continue;
				}
				if (purchase.getPurchaseState() == Purchase.PurchaseState.PENDING) {
					Game.runOnRenderThread(callback::onPending);
					return;
				}
				if (purchase.getPurchaseState() == Purchase.PurchaseState.PURCHASED) {
					acknowledge(purchase);
					String token = purchase.getPurchaseToken();
					Game.runOnRenderThread(() -> callback.onToken(token));
					return;
				}
			}
		}
		Game.runOnRenderThread(() -> callback.onUnavailable("no_purchase"));
	}

	private void acknowledge(Purchase purchase) {
		if (purchase.isAcknowledged() || client == null) {
			return;
		}
		client.acknowledgePurchase(
				AcknowledgePurchaseParams.newBuilder()
						.setPurchaseToken(purchase.getPurchaseToken())
						.build(),
				result -> {
				});
	}

	private void query(String productId, ProductCallback callback) {
		if (client == null || !ready || !client.isReady() || productId == null || productId.isEmpty()) {
			callback.onProduct(null, "billing_not_ready");
			return;
		}
		List<QueryProductDetailsParams.Product> products = new ArrayList<>();
		products.add(QueryProductDetailsParams.Product.newBuilder()
				.setProductId(productId)
				.setProductType(BillingClient.ProductType.INAPP)
				.build());
		client.queryProductDetailsAsync(
				QueryProductDetailsParams.newBuilder().setProductList(products).build(),
				(BillingResult billingResult, QueryProductDetailsResult result) -> {
					List<ProductDetails> list = result == null ? null : result.getProductDetailsList();
					if (billingResult.getResponseCode() != BillingClient.BillingResponseCode.OK
							|| list == null || list.isEmpty()) {
						callback.onProduct(null, "product_unavailable");
						return;
					}
					callback.onProduct(list.get(0), null);
				});
	}

	private interface ProductCallback {
		void onProduct(ProductDetails details, String error);
	}
}
