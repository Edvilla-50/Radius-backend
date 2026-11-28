package com.Radius.backend.controllers;

import com.Radius.backend.Entity.SpotifyLink;
import com.Radius.backend.Services.SpotifyService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;

import java.time.Instant;

@RestController
@RequestMapping("/api/spotify")
public class SpotifyController {

    private final SpotifyService service;

    public SpotifyController(SpotifyService service) {
        this.service = service;
    }

    public static class ConnectRequest {
        public String code;
    }

    public record TrackResponse(String trackName, String artist,
                                String albumArtUrl, String trackUrl, Instant playedAt) {
        static TrackResponse from(SpotifyLink l) {
            return new TrackResponse(l.getTrackName(), l.getArtist(),
                    l.getAlbumArtUrl(), l.getTrackUrl(), l.getPlayedAt());
        }
    }

    @PostMapping("/connect/{userId}")
    public ResponseEntity<?> connect(@PathVariable Long userId,
                                     @RequestBody ConnectRequest req) {
        if (req == null || req.code == null || req.code.isBlank()) {
            return ResponseEntity.badRequest().body("Spotify code is missing.");
        }
        try {
            return ResponseEntity.ok(TrackResponse.from(service.connect(userId, req.code)));
        } catch (HttpClientErrorException e) {
            return ResponseEntity.badRequest().body("Spotify rejected the authorization code.");
        }
    }

    @GetMapping("/{userId}")
    public ResponseEntity<?> recent(@PathVariable Long userId) {
        return service.getRecent(userId)
                .<ResponseEntity<?>>map(l -> ResponseEntity.ok(TrackResponse.from(l)))
                .orElse(ResponseEntity.noContent().build());
    }

    @DeleteMapping("/disconnect/{userId}")
    public ResponseEntity<Void> disconnect(@PathVariable Long userId) {
        service.disconnect(userId);
        return ResponseEntity.noContent().build();
    }
}