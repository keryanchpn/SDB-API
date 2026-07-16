package com.example.admin;

import com.example.community.CommunityPostView;
import com.example.community.CommunityService;
import com.example.community.ModerationRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final CommunityService communityService;

    public AdminController(AdminService adminService, CommunityService communityService) {
        this.adminService = adminService;
        this.communityService = communityService;
    }

    @PostMapping("/players/{username}/ban")
    public ResponseEntity<Void> ban(@PathVariable String username) {
        adminService.ban(username);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/players/{username}/ban")
    public ResponseEntity<Void> unban(@PathVariable String username) {
        adminService.unban(username);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/community/posts/{id}")
    public CommunityPostView moderate(@PathVariable long id,
                                      @Valid @RequestBody ModerationRequest request) {
        return communityService.moderate(id, request);
    }
}
