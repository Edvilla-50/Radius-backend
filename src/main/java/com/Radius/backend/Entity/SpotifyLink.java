package com.Radius.backend.Entity;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "spotify_link")
public class SpotifyLink {

    @Id
    private Long userId;

    @Column(nullable = false, length = 512)
    private String refreshToken;

    private String trackName;
    private String artist;

    @Column(length = 512)
    private String albumArtUrl;

    @Column(length = 512)
    private String trackUrl;

    private Instant playedAt;
    private Instant updatedAt;

    public SpotifyLink() {}

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }

    public String getTrackName() { return trackName; }
    public void setTrackName(String trackName) { this.trackName = trackName; }

    public String getArtist() { return artist; }
    public void setArtist(String artist) { this.artist = artist; }

    public String getAlbumArtUrl() { return albumArtUrl; }
    public void setAlbumArtUrl(String albumArtUrl) { this.albumArtUrl = albumArtUrl; }

    public String getTrackUrl() { return trackUrl; }
    public void setTrackUrl(String trackUrl) { this.trackUrl = trackUrl; }

    public Instant getPlayedAt() { return playedAt; }
    public void setPlayedAt(Instant playedAt) { this.playedAt = playedAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}