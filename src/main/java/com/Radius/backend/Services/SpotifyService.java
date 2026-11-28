package com.Radius.backend.Services;

import com.Radius.backend.Bases.SpotifyLinkRepository;
import com.Radius.backend.Entity.SpotifyLink;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class SpotifyService {

    private static final String TOKEN_URL = "https://accounts.spotify.com/api/token";
    private static final String RECENT_URL =
            "https://api.spotify.com/v1/me/player/recently-played?limit=1";
    private static final long STALE_SECONDS = 90;

    @Value("${SPOTIFY_CLIENT_ID}")
    private String clientId;

    @Value("${SPOTIFY_CLIENT_SECRET}")
    private String clientSecret;

    @Value("${SPOTIFY_REDIRECT_URI}")
    private String redirectUri;

    private final SpotifyLinkRepository repo;
    private final RestTemplate rest = new RestTemplate();

    public SpotifyService(SpotifyLinkRepository repo) {
        this.repo = repo;
    }

    // Called once, after the user approves on Spotify
    public SpotifyLink connect(Long userId, String code) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("code", code);
        form.add("redirect_uri", redirectUri);

        JsonNode tokens = postToken(form);

        SpotifyLink link = repo.findById(userId).orElseGet(SpotifyLink::new);
        link.setUserId(userId);
        if (tokens.hasNonNull("refresh_token")) {
    link.setRefreshToken(tokens.get("refresh_token").asText());
}
        repo.save(link);

        refreshTrack(link, tokens.get("access_token").asText());
        return link;
    }

    // Used by the widget endpoint; only calls Spotify if the cache is stale
    public Optional<SpotifyLink> getRecent(Long userId) {
        Optional<SpotifyLink> opt = repo.findById(userId);
        if (opt.isEmpty()) return Optional.empty();

        SpotifyLink link = opt.get();
        boolean fresh = link.getUpdatedAt() != null
                && Duration.between(link.getUpdatedAt(), Instant.now()).getSeconds() < STALE_SECONDS;
        if (fresh) return Optional.of(link);

        try {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "refresh_token");
            form.add("refresh_token", link.getRefreshToken());

            JsonNode tokens = postToken(form);
            if (tokens.hasNonNull("refresh_token")) {   // Spotify sometimes rotates it
                if (tokens.hasNonNull("refresh_token")) {
    link.setRefreshToken(tokens.get("refresh_token").asText());
}
            }
            refreshTrack(link, tokens.get("access_token").asText());
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().value() == 400 || e.getStatusCode().value() == 401) {
                repo.delete(link);                       // user revoked access
                return Optional.empty();
            }
            // other errors (429, 5xx): serve the stale cache instead of failing
        }
        return Optional.of(link);
    }

    public void disconnect(Long userId) {
        repo.deleteById(userId);
    }

    private void refreshTrack(SpotifyLink link, String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);

        JsonNode body = rest.exchange(RECENT_URL, HttpMethod.GET,
                new HttpEntity<>(headers), JsonNode.class).getBody();

        JsonNode items = body == null ? null : body.get("items");
        if (items != null && items.size() > 0) {
            JsonNode item = items.get(0);
            JsonNode track = item.get("track");
            JsonNode images = track.get("album").get("images");

            link.setTrackName(track.get("name").asText());
            link.setArtist(track.get("artists").get(0).get("name").asText());
            link.setAlbumArtUrl(images.size() > 0 ? images.get(0).get("url").asText() : null);
            link.setTrackUrl(track.get("external_urls").get("spotify").asText());
            link.setPlayedAt(Instant.parse(item.get("played_at").asText()));
        }
        link.setUpdatedAt(Instant.now());
        repo.save(link);
    }

    private JsonNode postToken(MultiValueMap<String, String> form) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.setBasicAuth(clientId, clientSecret);

        return rest.postForObject(TOKEN_URL, new HttpEntity<>(form, headers), JsonNode.class);
    }
}