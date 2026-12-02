package com.kevin2holt.vanillaextras.client.account;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

// Microsoft account sign-in for Minecraft, as the official launcher does it:
//
//     1. Microsoft device code (the player enters a short code at microsoft.com/link) or a saved refresh token
//     2. Xbox Live user token
//     3. XSTS token for Minecraft services
//     4. Minecraft access token, then the Minecraft profile (name and UUID)
//
// The mod never sees a password; Microsoft only hands back tokens. Step 4 only works with an
// Azure app ID that Mojang has approved for Minecraft sign-in (set in the config).
// All requests go only to Microsoft, Xbox Live, and Minecraft services.
public final class MicrosoftSignIn {
	private static final String DEVICE_CODE_URL = "https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode";
	private static final String TOKEN_URL = "https://login.microsoftonline.com/consumers/oauth2/v2.0/token";
	private static final String XBOX_USER_URL = "https://user.auth.xboxlive.com/user/authenticate";
	private static final String XSTS_URL = "https://xsts.auth.xboxlive.com/xsts/authorize";
	private static final String MINECRAFT_LOGIN_URL = "https://api.minecraftservices.com/authentication/login_with_xbox";
	private static final String MINECRAFT_PROFILE_URL = "https://api.minecraftservices.com/minecraft/profile";
	private static final String SCOPE = "XboxLive.signin offline_access";
	private static final String DEVICE_CODE_GRANT = "urn:ietf:params:oauth:grant-type:device_code";
	private static final Duration TIMEOUT = Duration.ofSeconds(20);
	private static final int HTTP_OK = 200;
	private static final int HTTP_UNAUTHORIZED = 401;

	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();


	private MicrosoftSignIn() {
	}


	public record DeviceCode(String deviceCode, String userCode, String verificationUri, int intervalSeconds, int expiresInSeconds) {
	}


	// refreshToken: keep it to sign in again later without the device code
	public record SignInResult(String playerName, UUID playerId, String minecraftToken, String refreshToken) {
	}


	public static DeviceCode requestDeviceCode(String clientId) throws IOException, InterruptedException {

		JsonObject response = postForm(DEVICE_CODE_URL, Map.of("client_id", clientId, "scope", SCOPE));
		return new DeviceCode(
			response.get("device_code").getAsString(),
			response.get("user_code").getAsString(),
			response.get("verification_uri").getAsString(),
			response.get("interval").getAsInt(),
			response.get("expires_in").getAsInt()
		);
	}


	// Waits until the player finishes at microsoft.com/link (or the code expires), then signs in fully
	public static SignInResult finishDeviceCode(String clientId, DeviceCode code) throws IOException, InterruptedException {

		long deadline = System.currentTimeMillis() + code.expiresInSeconds() * 1000L;
		int intervalSeconds = Math.max(1, code.intervalSeconds());

		while (System.currentTimeMillis() < deadline) {
			Thread.sleep(intervalSeconds * 1000L);

			HttpResponse<String> response = sendForm(TOKEN_URL, Map.of("client_id", clientId, "grant_type", DEVICE_CODE_GRANT, "device_code", code.deviceCode()));
			JsonObject body = JsonParser.parseString(response.body()).getAsJsonObject();
			if (response.statusCode() == HTTP_OK) {
				return finishWithMicrosoftTokens(body);
			}

			String error = body.has("error") ? body.get("error").getAsString() : "unknown";
			switch (error) {
				case "authorization_pending" -> {
					// Player hasn't finished yet
				}
				case "slow_down" -> intervalSeconds += 5;
				default -> throw new IOException("Microsoft sign-in failed: " + error);
			}
		}

		throw new IOException("The sign-in code expired");
	}


	public static SignInResult refresh(String clientId, String refreshToken) throws IOException, InterruptedException {

		JsonObject body = postForm(TOKEN_URL, Map.of("client_id", clientId, "grant_type", "refresh_token", "refresh_token", refreshToken, "scope", SCOPE));
		return finishWithMicrosoftTokens(body);
	}


	// True when Minecraft services still accept the token (false means "invalid session")
	public static boolean isMinecraftTokenValid(String minecraftToken) throws IOException, InterruptedException {

		HttpRequest request = HttpRequest.newBuilder(URI.create(MINECRAFT_PROFILE_URL))
			.timeout(TIMEOUT)
			.header("Authorization", "Bearer " + minecraftToken)
			.GET()
			.build();
		int status = HTTP.send(request, HttpResponse.BodyHandlers.ofString()).statusCode();
		return status != HTTP_UNAUTHORIZED;
	}



	private static SignInResult finishWithMicrosoftTokens(JsonObject microsoftTokens) throws IOException, InterruptedException {

		String microsoftAccessToken = microsoftTokens.get("access_token").getAsString();
		String refreshToken = microsoftTokens.get("refresh_token").getAsString();

		JsonObject xboxRequest = new JsonObject();
		JsonObject xboxProperties = new JsonObject();
		xboxProperties.addProperty("AuthMethod", "RPS");
		xboxProperties.addProperty("SiteName", "user.auth.xboxlive.com");
		xboxProperties.addProperty("RpsTicket", "d=" + microsoftAccessToken);
		xboxRequest.add("Properties", xboxProperties);
		xboxRequest.addProperty("RelyingParty", "http://auth.xboxlive.com");
		xboxRequest.addProperty("TokenType", "JWT");
		JsonObject xboxResponse = postJson(XBOX_USER_URL, xboxRequest, null);
		String xboxToken = xboxResponse.get("Token").getAsString();
		String userHash = xboxResponse.getAsJsonObject("DisplayClaims").getAsJsonArray("xui").get(0).getAsJsonObject().get("uhs").getAsString();

		JsonObject xstsRequest = new JsonObject();
		JsonObject xstsProperties = new JsonObject();
		JsonArray userTokens = new JsonArray();
		userTokens.add(xboxToken);
		xstsProperties.addProperty("SandboxId", "RETAIL");
		xstsProperties.add("UserTokens", userTokens);
		xstsRequest.add("Properties", xstsProperties);
		xstsRequest.addProperty("RelyingParty", "rp://api.minecraftservices.com/");
		xstsRequest.addProperty("TokenType", "JWT");
		String xstsToken = postJson(XSTS_URL, xstsRequest, null).get("Token").getAsString();

		JsonObject minecraftRequest = new JsonObject();
		minecraftRequest.addProperty("identityToken", "XBL3.0 x=" + userHash + ";" + xstsToken);
		String minecraftToken = postJson(MINECRAFT_LOGIN_URL, minecraftRequest, null).get("access_token").getAsString();

		HttpRequest profileRequest = HttpRequest.newBuilder(URI.create(MINECRAFT_PROFILE_URL))
			.timeout(TIMEOUT)
			.header("Authorization", "Bearer " + minecraftToken)
			.GET()
			.build();
		HttpResponse<String> profileResponse = HTTP.send(profileRequest, HttpResponse.BodyHandlers.ofString());
		if (profileResponse.statusCode() != HTTP_OK) {
			throw new IOException("This Microsoft account doesn't own Minecraft: Java Edition");
		}
		JsonObject profile = JsonParser.parseString(profileResponse.body()).getAsJsonObject();

		return new SignInResult(profile.get("name").getAsString(), parseUndashedUuid(profile.get("id").getAsString()), minecraftToken, refreshToken);
	}


	private static UUID parseUndashedUuid(String undashed) {

		String dashed = undashed.replaceFirst("(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}+)", "$1-$2-$3-$4-$5");
		return UUID.fromString(dashed);
	}


	private static JsonObject postForm(String url, Map<String, String> fields) throws IOException, InterruptedException {

		HttpResponse<String> response = sendForm(url, fields);
		if (response.statusCode() != HTTP_OK) {
			throw new IOException("Sign-in request failed (" + response.statusCode() + ")");
		}

		return JsonParser.parseString(response.body()).getAsJsonObject();
	}


	private static HttpResponse<String> sendForm(String url, Map<String, String> fields) throws IOException, InterruptedException {

		String form = fields.entrySet().stream()
			.map(entry -> URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8) + "=" + URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8))
			.collect(Collectors.joining("&"));

		HttpRequest request = HttpRequest.newBuilder(URI.create(url))
			.timeout(TIMEOUT)
			.header("Content-Type", "application/x-www-form-urlencoded")
			.POST(HttpRequest.BodyPublishers.ofString(form))
			.build();
		return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
	}


	private static JsonObject postJson(String url, JsonObject body, String bearerToken) throws IOException, InterruptedException {

		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
			.timeout(TIMEOUT)
			.header("Content-Type", "application/json")
			.header("Accept", "application/json")
			.POST(HttpRequest.BodyPublishers.ofString(body.toString()));
		if (bearerToken != null) {
			request.header("Authorization", "Bearer " + bearerToken);
		}

		HttpResponse<String> response = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
		if (response.statusCode() != HTTP_OK) {
			throw new IOException(describeFailure(url, response.statusCode()));
		}

		return JsonParser.parseString(response.body()).getAsJsonObject();
	}


	private static String describeFailure(String url, int status) {

		if (url.equals(MINECRAFT_LOGIN_URL) && status == 403) {
			return "Minecraft rejected the sign-in app ID (it needs Mojang's approval)";
		}
		if (url.equals(XSTS_URL) && status == HTTP_UNAUTHORIZED) {
			return "Xbox Live refused this account (no Xbox profile, or a child account without permission)";
		}

		return "Sign-in request failed (" + status + ")";
	}
}
