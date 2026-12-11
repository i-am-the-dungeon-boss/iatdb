package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.codedisaster.steamworks.SteamAPI;
import com.codedisaster.steamworks.SteamAuthTicket;
import com.codedisaster.steamworks.SteamLibraryLoaderLwjgl3;
import com.codedisaster.steamworks.SteamResult;
import com.codedisaster.steamworks.SteamUser;
import com.codedisaster.steamworks.SteamUserCallback;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.PlatformAccounts;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.PlatformSignIn;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.MasterKeyBilling;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.io.FileWriter;
import java.io.IOException;

/**
 * Steam sign-in via {@code GetAuthTicketForWebApi}. Installed only when
 * {@code STEAM_APP_ID} is set and the Steam client accepts {@code SteamAPI.init}.
 * Otherwise the desktop build keeps device auth and still launches.
 *
 * <p>Master Key checkout cannot be opened here. Steam's {@code InitTxn} needs
 * the publisher Web API key, and the backend does not expose an init route.
 * This class still records an order id if Steam authorizes one, so Restore
 * can send it to {@code POST /v1/entitlements/master-key/steam}.
 */
public final class SteamSignIn implements PlatformSignIn, MasterKeyBilling, SteamUserCallback {

	private static final String ORDER_FILE = "echoes-online/steam-master-key.dat";
	private static final String ORDER_KEY = "orderid";

	private final SteamUser user;
	private final String identity;
	private PlatformSignIn.CredentialCallback credentialCallback;
	private TokenCallback purchaseCallback;
	private SteamAuthTicket heldTicket;
	private volatile boolean running = true;

	private SteamSignIn(String identity) {
		this.identity = identity != null && !identity.isEmpty() ? identity : "hero-echoes";
		this.user = new SteamUser(this);
	}

	public static void installIfConfigured() {
		String appId = EchoBuildConfig.STEAM_APP_ID;
		if (appId == null || appId.trim().isEmpty()) {
			return;
		}
		try {
			writeAppIdFile(appId.trim());
			if (!SteamAPI.loadLibraries(new SteamLibraryLoaderLwjgl3())) {
				return;
			}
			if (!SteamAPI.init()) {
				return;
			}
			SteamSignIn signIn = new SteamSignIn(EchoBuildConfig.STEAM_AUTH_IDENTITY);
			PlatformAccounts.signIn = signIn;
			PlatformAccounts.masterKeyBilling = signIn;
			Thread pump = new Thread(signIn::pump, "steam-callbacks");
			pump.setDaemon(true);
			pump.start();
		} catch (Throwable ignored) {
			PlatformAccounts.signIn = null;
			PlatformAccounts.masterKeyBilling = null;
		}
	}

	@Override
	public String provider() {
		return "steam";
	}

	@Override
	public boolean available() {
		return true;
	}

	@Override
	public void requestSilentCredential(CredentialCallback callback) {
		requestTicket(callback);
	}

	@Override
	public void requestInteractiveCredential(CredentialCallback callback) {
		requestTicket(callback);
	}

	private void requestTicket(CredentialCallback callback) {
		if (heldTicket != null) {
			user.cancelAuthTicket(heldTicket);
			heldTicket = null;
		}
		credentialCallback = callback;
		user.getAuthTicketForWebApi(identity);
	}

	@Override
	public void onGetTicketForWebApi(SteamAuthTicket authTicket, SteamResult result, byte[] ticketData) {
		CredentialCallback callback = credentialCallback;
		credentialCallback = null;
		if (callback == null) {
			return;
		}
		if (result != SteamResult.OK || ticketData == null || ticketData.length == 0) {
			callback.onUnavailable();
			return;
		}
		// The byte array is invalid after this callback returns. Copy it first.
		// Do not cancel the ticket here: Steam rejects a ticket that was cancelled
		// before the backend calls AuthenticateUserTicket.
		byte[] copy = new byte[ticketData.length];
		System.arraycopy(ticketData, 0, copy, 0, ticketData.length);
		heldTicket = authTicket;
		callback.onCredential(hex(copy));
	}

	@Override
	public void formattedPrice(String productId, PriceCallback callback) {
		callback.onPrice("");
	}

	@Override
	public void purchase(String productId, TokenCallback callback) {
		// The overlay only opens after InitTxn, which this client cannot call.
		purchaseCallback = callback;
		callback.onUnavailable("steam_checkout_unavailable");
	}

	@Override
	public void restore(String productId, TokenCallback callback) {
		String orderId = readOrderId();
		if (orderId.isEmpty()) {
			callback.onUnavailable("no_purchase");
			return;
		}
		callback.onToken(orderId);
	}

	@Override
	public void onMicroTxnAuthorization(int appID, long orderID, boolean authorized) {
		if (!authorized || orderID == 0L) {
			TokenCallback callback = purchaseCallback;
			purchaseCallback = null;
			if (callback != null) {
				callback.onCanceled();
			}
			return;
		}
		String orderId = Long.toString(orderID);
		writeOrderId(orderId);
		TokenCallback callback = purchaseCallback;
		purchaseCallback = null;
		if (callback != null) {
			callback.onToken(orderId);
		}
	}

	private void pump() {
		while (running) {
			try {
				SteamAPI.runCallbacks();
				Thread.sleep(50L);
			} catch (InterruptedException interrupted) {
				Thread.currentThread().interrupt();
				return;
			} catch (Throwable ignored) {
				return;
			}
		}
	}

	private static void writeAppIdFile(String appId) {
		FileWriter writer = null;
		try {
			writer = new FileWriter("steam_appid.txt");
			writer.write(appId);
		} catch (IOException ignored) {
		} finally {
			if (writer != null) {
				try {
					writer.close();
				} catch (IOException ignored) {
				}
			}
		}
	}

	private static void writeOrderId(String orderId) {
		try {
			Bundle bundle = new Bundle();
			bundle.put(ORDER_KEY, orderId);
			FileUtils.bundleToFile(ORDER_FILE, bundle);
		} catch (IOException ignored) {
		}
	}

	private static String readOrderId() {
		try {
			if (!FileUtils.fileExists(ORDER_FILE)) {
				return "";
			}
			Bundle bundle = FileUtils.bundleFromFile(ORDER_FILE);
			String value = bundle.getString(ORDER_KEY);
			return value != null ? value : "";
		} catch (IOException ignored) {
			return "";
		}
	}

	static String hex(byte[] data) {
		char[] digits = "0123456789abcdef".toCharArray();
		char[] out = new char[data.length * 2];
		for (int i = 0; i < data.length; i++) {
			int value = data[i] & 0xff;
			out[i * 2] = digits[value >>> 4];
			out[i * 2 + 1] = digits[value & 0x0f];
		}
		return new String(out);
	}
}
