package com.example.community;

import java.time.Instant;

public record CommunityPostView(long id, String author, String content, String status, Instant createdAt) {
}
