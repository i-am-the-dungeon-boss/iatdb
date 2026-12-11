package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.heroechoes.online.PlatformAccounts;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.DungeonPreview;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.MasterKeyGrant;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.MasterKeyOffer;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeonClient;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.MasterKeyBilling;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Game;
import com.watabou.utils.DeviceCompat;

/**
 * Master Key prompt. The price and product id come from the entitlement route.
 * When the price is empty, the store's own formatted price is shown.
 */
public class WndMasterKey extends Window {

	private static final int MARGIN = 2;
	private static final int BUTTON_HEIGHT = 18;

	private final String afterDungeonId;
	private final String joinCode;
	private RenderedTextBlock priceLine;

	private WndMasterKey(String body, String afterDungeonId, String joinCode) {
		this.afterDungeonId = afterDungeonId;
		this.joinCode = joinCode;

		int width = PixelScene.landscape() ? 144 : 120;
		float pos = MARGIN;

		RenderedTextBlock title = PixelScene.renderTextBlock(Messages.get(this, "title"), 9);
		title.hardlight(TITLE_COLOR);
		title.maxWidth(width);
		title.setPos(0, pos);
		add(title);
		pos = title.bottom() + MARGIN;

		RenderedTextBlock text = PixelScene.renderTextBlock(6);
		text.text(body, width);
		text.setPos(0, pos);
		add(text);
		pos = text.bottom() + MARGIN;

		priceLine = PixelScene.renderTextBlock(Messages.get(this, "price_loading"), 6);
		priceLine.maxWidth(width);
		priceLine.setPos(0, pos);
		add(priceLine);
		pos = priceLine.bottom() + MARGIN;

		RedButton buy = new RedButton(Messages.get(this, "buy")) {
			@Override
			protected void onClick() {
				buy();
			}
		};
		buy.setRect(0, pos, width, BUTTON_HEIGHT);
		add(buy);
		pos += BUTTON_HEIGHT + MARGIN;

		RedButton restore = new RedButton(Messages.get(this, "restore")) {
			@Override
			protected void onClick() {
				restore();
			}
		};
		restore.setRect(0, pos, width, BUTTON_HEIGHT);
		add(restore);
		pos += BUTTON_HEIGHT + MARGIN;

		RedButton later = new RedButton(Messages.get(this, "later")) {
			@Override
			protected void onClick() {
				hide();
			}
		};
		later.setRect(0, pos, width, BUTTON_HEIGHT);
		add(later);
		pos += BUTTON_HEIGHT;

		resize(width, (int) pos);
		PrivateDungeonFlow.loadMasterKey(this::applyOffer);
	}

	/** Key Seat: the Private Dungeon already has five players. */
	public static void showForJoin(DungeonPreview preview, String code) {
		String body = Messages.get(WndMasterKey.class, "key_seat_body",
				preview.name, preview.masterName, preview.challengerCount);
		PrivateDungeonFlow.show(new WndMasterKey(body, null, code));
	}

	/** Sealed Dungeon Master buying the key to Unseal now. */
	public static void showToUnseal(String dungeonId) {
		PrivateDungeonFlow.show(new WndMasterKey(
				Messages.get(WndMasterKey.class, "unseal_body"), dungeonId, null));
	}

	private void applyOffer(MasterKeyOffer offer) {
		if (offer.owned) {
			priceLine.text(Messages.get(this, "owned"));
			return;
		}
		if (offer.hasPrice()) {
			priceLine.text(Messages.get(this, "price", offer.price));
			return;
		}
		MasterKeyBilling billing = PlatformAccounts.masterKeyBilling;
		String productId = productId(offer);
		if (billing == null || !billing.available() || productId.isEmpty()) {
			priceLine.text(Messages.get(this, "price_store"));
			return;
		}
		billing.formattedPrice(productId, formatted -> {
			Game.runOnRenderThread(() -> {
				if (formatted != null && formatted.length() > 0) {
					priceLine.text(Messages.get(WndMasterKey.class, "price", formatted));
				} else {
					priceLine.text(Messages.get(WndMasterKey.class, "price_store"));
				}
			});
		});
	}

	private void buy() {
		PrivateDungeonFlow.loadMasterKey(offer -> {
			if (offer.owned) {
				onOwned();
				return;
			}
			String productId = productId(offer);
			MasterKeyBilling billing = PlatformAccounts.masterKeyBilling;
			if (billing == null || !billing.available() || productId.isEmpty()) {
				PrivateDungeonFlow.show(new WndError(Messages.get(WndMasterKey.class, "not_configured")));
				return;
			}
			billing.purchase(productId, new MasterKeyBilling.TokenCallback() {
				@Override
				public void onToken(String token) {
					verify(token, store());
				}

				@Override
				public void onPending() {
					Game.runOnRenderThread(() -> PrivateDungeonFlow.show(
							new WndError(Messages.get(WndMasterKey.class, "pending"))));
				}

				@Override
				public void onCanceled() {
				}

				@Override
				public void onUnavailable(String reason) {
					Game.runOnRenderThread(() -> PrivateDungeonFlow.show(new WndError(unavailable(reason))));
				}
			});
		});
	}

	private void restore() {
		PrivateDungeonFlow.loadMasterKey(offer -> {
			if (offer.owned) {
				onOwned();
				return;
			}
			MasterKeyBilling billing = PlatformAccounts.masterKeyBilling;
			String productId = productId(offer);
			if (billing == null || !billing.available()) {
				PrivateDungeonFlow.show(new WndError(Messages.get(WndMasterKey.class, "restore_none")));
				return;
			}
			billing.restore(productId, new MasterKeyBilling.TokenCallback() {
				@Override
				public void onToken(String token) {
					verify(token, store());
				}

				@Override
				public void onPending() {
					Game.runOnRenderThread(() -> PrivateDungeonFlow.show(
							new WndError(Messages.get(WndMasterKey.class, "pending"))));
				}

				@Override
				public void onCanceled() {
				}

				@Override
				public void onUnavailable(String reason) {
					Game.runOnRenderThread(() -> PrivateDungeonFlow.show(
							new WndError(Messages.get(WndMasterKey.class, "restore_none"))));
				}
			});
		});
	}

	private void verify(String token, String store) {
		new Thread(() -> {
			try {
				PrivateDungeonClient api = PrivateDungeonClient.createDefault();
				MasterKeyGrant grant = "steam".equals(store)
						? api.verifySteamPurchase(token)
						: api.verifyPlayPurchase(token);
				Game.runOnRenderThread(() -> {
					if (grant.owned) {
						onOwned();
					} else {
						PrivateDungeonFlow.show(new WndError(Messages.get(WndMasterKey.class, "not_owned")));
					}
				});
			} catch (Exception e) {
				Game.runOnRenderThread(() -> PrivateDungeonFlow.show(
						new WndError(Messages.get(WndPrivateDungeons.class, "failed"))));
			}
		}, "master-key-verify").start();
	}

	private void onOwned() {
		hide();
		if (joinCode != null && joinCode.length() > 0) {
			PrivateDungeonFlow.show(new WndOptions(
					Messages.get(this, "purchased_title"),
					Messages.get(this, "purchased_body"),
					Messages.get(this, "join_now"),
					Messages.get(this, "later")) {
				@Override
				protected void onSelect(int index) {
					if (index == 0) {
						PrivateDungeonFlow.join(joinCode);
					}
				}
			});
			return;
		}
		if (afterDungeonId != null && afterDungeonId.length() > 0) {
			PrivateDungeonFlow.openDungeon(afterDungeonId);
			return;
		}
		PrivateDungeonFlow.show(new WndMessage(Messages.get(this, "purchased_body")));
	}

	private static String productId(MasterKeyOffer offer) {
		if (DeviceCompat.isDesktop()) {
			return offer.steamItemId != null ? offer.steamItemId : "";
		}
		return offer.playProductId != null ? offer.playProductId : "";
	}

	private static String store() {
		return DeviceCompat.isDesktop() ? "steam" : "play";
	}

	private static String unavailable(String reason) {
		if ("steam_checkout_unavailable".equals(reason)) {
			return Messages.get(WndMasterKey.class, "steam_checkout");
		}
		return Messages.get(WndMasterKey.class, "not_configured");
	}
}
