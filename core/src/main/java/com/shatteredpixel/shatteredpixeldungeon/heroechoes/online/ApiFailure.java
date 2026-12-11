package com.shatteredpixel.shatteredpixeldungeon.heroechoes.online;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Parsed hero-echoes error body. {@code detail} is either a string code or a
 * field map of message arrays.
 */
public final class ApiFailure {

	public final int status;
	public final String code;
	public final String field;
	public final String message;
	public final String provider;

	public ApiFailure(int status, String code, String field, String message, String provider) {
		this.status = status;
		this.code = code != null ? code : "";
		this.field = field != null ? field : "";
		this.message = message != null ? message : "";
		this.provider = provider != null ? provider : "";
	}

	public static ApiFailure from(EchoHttpTransport.HttpException error) {
		if (error == null) {
			return new ApiFailure(0, "", "", "", "");
		}
		return parse(error.statusCode, error.responseBody);
	}

	public static ApiFailure parse(int status, String body) {
		String code = "";
		String field = "";
		String message = "";
		String provider = "";
		if (body != null && !body.isEmpty()) {
			try {
				JSONObject json = new JSONObject(body);
				provider = json.optString("provider", "");
				Object detail = json.opt("detail");
				if (detail instanceof String) {
					code = (String) detail;
					message = code;
				} else if (detail instanceof JSONObject) {
					JSONObject fields = (JSONObject) detail;
					JSONArray names = fields.names();
					if (names != null && names.length() > 0) {
						field = names.optString(0, "");
						code = field;
						Object value = fields.opt(field);
						if (value instanceof JSONArray && ((JSONArray) value).length() > 0) {
							message = ((JSONArray) value).optString(0, "");
						} else if (value instanceof String) {
							message = (String) value;
						}
					}
				}
			} catch (Exception ignored) {
				message = "";
			}
		}
		return new ApiFailure(status, code, field, message, provider);
	}

	public boolean isUsernameRequired() {
		return status == 422 && "username".equals(field) && !isUsernameTaken();
	}

	public boolean isUsernameTaken() {
		if (status != 422 || !"username".equals(field)) {
			return false;
		}
		String lower = message.toLowerCase();
		return lower.contains("taken") || lower.contains("already");
	}

	public boolean isLinkCodeInvalid() {
		return status == 422 && "link_code".equals(field);
	}

	public boolean isAuthConflict() {
		return status == 409 && "auth_link_conflict".equals(code);
	}

	/** Outcomes the player can act on; not worth a crash report. */
	public boolean isExpected() {
		return status == 401 || status == 403 || status == 404
				|| status == 409 || status == 422 || status == 503;
	}
}
