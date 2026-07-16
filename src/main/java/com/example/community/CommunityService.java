package com.example.community;

import com.example.common.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class CommunityService {

    private final AtomicLong sequence = new AtomicLong();
    private final Map<Long, CommunityPostView> posts = new ConcurrentHashMap<>();

    public CommunityPostView create(String authenticatedAuthor, CommunityPostRequest request) {
        long id = sequence.incrementAndGet();
        CommunityPostView post = new CommunityPostView(id, authenticatedAuthor, request.content(), "PENDING", Instant.now());
        posts.put(id, post);
        return post;
    }

    public List<CommunityPostView> findPublic() {
        return posts.values().stream()
                .filter(post -> "PUBLISHED".equals(post.status()))
                .sorted(Comparator.comparing(CommunityPostView::createdAt).reversed())
                .toList();
    }

    public List<CommunityPostView> findAll() {
        return posts.values().stream()
                .sorted(Comparator.comparing(CommunityPostView::createdAt).reversed())
                .toList();
    }

    public CommunityPostView moderate(long id, ModerationRequest request) {
        CommunityPostView current = posts.get(id);
        if (current == null) {
            throw new ResourceNotFoundException("Publication", id);
        }
        CommunityPostView updated = new CommunityPostView(current.id(), current.author(), current.content(),
                request.status(), current.createdAt());
        posts.put(id, updated);
        return updated;
    }
}
