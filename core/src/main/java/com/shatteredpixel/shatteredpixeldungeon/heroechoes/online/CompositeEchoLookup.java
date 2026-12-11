package com.shatteredpixel.shatteredpixeldungeon.heroechoes.online;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.Echo;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.EchoPlayMode;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.EchoStorage;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.SentryCrashReporting;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.policy.EchoPolicy;
import com.shatteredpixel.shatteredpixeldungeon.heroechoes.privatedungeon.PrivateDungeonRun;
import com.shatteredpixel.shatteredpixeldungeon.levels.EchoReplacementDecider;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.Strings;

public final class CompositeEchoLookup implements EchoReplacementDecider.EchoLookup {

	/** 2 attempts total (initial + 1 automatic retry). */
	static final int RANKED_ATTEMPTS = 2;

	/** Testable backoff between ranked auto-retries; production default 300ms. */
	static long rankedRetryDelayMs = 300L;

	private static EchoReplacementDecider.EchoLookup lookup;

	private final EchoClient client;
	private final EchoReplacementDecider.EchoLookup localLookup;

	public CompositeEchoLookup(EchoClient client, EchoReplacementDecider.EchoLookup localLookup) {
		this.client = client;
		this.localLookup = localLookup;
	}

	public static EchoReplacementDecider.EchoLookup echoLookup() {
		if (lookup == null) {
			lookup = new CompositeEchoLookup(
					EchoClient.createDefault(),
					new EchoStorage());
		}
		return lookup;
	}

	/** Test-only override for the process-wide echo lookup. */
	public static void setEchoLookupForTests(EchoReplacementDecider.EchoLookup override) {
		lookup = override;
	}

	public static void resetForTests() {
		lookup = null;
		rankedRetryDelayMs = 300L;
		EchoOnlineSync.setDefaultForTests(null);
	}

	@Override
	public EchoLookupOutcome findEchoForDepth(int depth) {
		DeviceCompat.log("EchoFetch", "lookup depth=" + depth + " mode=" + Dungeon.echoPlayMode);
		if (Dungeon.echoPlayMode == EchoPlayMode.PRIVATE_DUNGEON) {
			return fetchPrivateDungeonEcho(depth);
		}
		if (Dungeon.echoPlayMode == EchoPlayMode.RANKED) {
			return fetchRankedEcho(depth);
		}
		return fetchLocalEcho(depth);
	}

	private EchoLookupOutcome fetchLocalEcho(int depth) {
		try {
			EchoLookupOutcome local = localLookup.findEchoForDepth(depth);
			if (!local.isFound()) {
				DeviceCompat.log("EchoFetch", "local depth=" + depth + " " + local.status);
				return local;
			}
			if (Dungeon.echoPlayMode != EchoPlayMode.SOLO) {
				DeviceCompat.log("EchoFetch", "local depth=" + depth + " FOUND (no remote policy)");
				return local;
			}
			if (!EchoOnlineSettings.isConfigured()) {
				DeviceCompat.log("EchoFetch", "local depth=" + depth + " UNAVAILABLE (online not configured)");
				return EchoLookupOutcome.error(EchoLookupOutcome.FailureKind.UNAVAILABLE);
			}
			Echo echo = local.result.echo;
			EchoLookupOutcome last = EchoLookupOutcome.error(EchoLookupOutcome.FailureKind.NETWORK);
			for (int attempt = 0; attempt < RANKED_ATTEMPTS; attempt++) {
				if (attempt > 0) {
					sleepRetryDelay();
				}
				DeviceCompat.log("EchoFetch", "solo policy attempt " + (attempt + 1)
						+ "/" + RANKED_ATTEMPTS + " echo_id=" + echo.echoId);
				EchoPolicy remotePolicy = client.fetchEchoPolicy(echo);
				if (remotePolicy == null) {
					last = EchoLookupOutcome.error(EchoLookupOutcome.FailureKind.NETWORK);
					continue;
				}
				if (!remotePolicy.isSupported()) {
					last = EchoLookupOutcome.error(EchoLookupOutcome.FailureKind.DECODE);
					continue;
				}
				if (localLookup instanceof EchoStorage) {
					((EchoStorage) localLookup).save(echo, remotePolicy);
				}
				DeviceCompat.log("EchoFetch", "solo depth=" + depth + " FOUND echo_id=" + echo.echoId);
				return EchoLookupOutcome.found(new EchoFetchResult(echo, remotePolicy));
			}
			DeviceCompat.log("EchoFetch", "solo depth=" + depth + " ERROR " + last.failureKind);
			return last;
		} catch (Exception unexpected) {
			DeviceCompat.log("EchoFetch", "local depth=" + depth + " UNKNOWN: " + unexpected.getMessage());
			SentryCrashReporting.report(unexpected);
			return EchoLookupOutcome.error(EchoLookupOutcome.FailureKind.UNKNOWN);
		}
	}

	private EchoLookupOutcome fetchPrivateDungeonEcho(int depth) {
		String id = PrivateDungeonRun.id();
		if (Strings.isBlank(id) || !EchoOnlineSettings.isConfigured()) {
			DeviceCompat.log("EchoFetch", "private dungeon depth=" + depth + " UNAVAILABLE");
			return EchoLookupOutcome.error(EchoLookupOutcome.FailureKind.UNAVAILABLE);
		}
		EchoLookupOutcome last = EchoLookupOutcome.error(EchoLookupOutcome.FailureKind.UNKNOWN);
		for (int attempt = 0; attempt < RANKED_ATTEMPTS; attempt++) {
			if (attempt > 0) {
				sleepRetryDelay();
			}
			DeviceCompat.log("EchoFetch", "private dungeon attempt " + (attempt + 1)
					+ "/" + RANKED_ATTEMPTS + " depth=" + depth);
			last = client.fetchEcho(depth, id);
			if (!last.isError()) {
				return last;
			}
		}
		return last;
	}

	private EchoLookupOutcome fetchRankedEcho(int depth) {
		if (!EchoOnlineSettings.canSyncOnline()) {
			DeviceCompat.log("EchoFetch", "ranked depth=" + depth + " UNAVAILABLE (cannot sync)");
			return EchoLookupOutcome.error(EchoLookupOutcome.FailureKind.UNAVAILABLE);
		}
		EchoLookupOutcome last = EchoLookupOutcome.error(EchoLookupOutcome.FailureKind.UNKNOWN);
		for (int attempt = 0; attempt < RANKED_ATTEMPTS; attempt++) {
			if (attempt > 0) {
				sleepRetryDelay();
			}
			DeviceCompat.log("EchoFetch", "ranked attempt " + (attempt + 1)
					+ "/" + RANKED_ATTEMPTS + " depth=" + depth);
			last = client.fetchEcho(depth);
			if (!last.isError()) {
				return last;
			}
		}
		DeviceCompat.log("EchoFetch", "ranked depth=" + depth + " ERROR " + last.failureKind
				+ (last.httpStatus > 0 ? " http=" + last.httpStatus : ""));
		return last;
	}

	private static void sleepRetryDelay() {
		if (rankedRetryDelayMs <= 0) {
			return;
		}
		try {
			Thread.sleep(rankedRetryDelayMs);
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
		}
	}
}
