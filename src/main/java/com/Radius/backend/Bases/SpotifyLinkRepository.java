package com.Radius.backend.Bases;

import com.Radius.backend.Entity.SpotifyLink;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpotifyLinkRepository extends JpaRepository<SpotifyLink, Long> {
}