package com.krikbuzz.live.dto;

import java.util.UUID;

public record LeaderboardEntry(int rank, UUID userId, String username, int points) {
}
