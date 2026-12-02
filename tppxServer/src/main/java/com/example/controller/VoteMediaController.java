package com.example.controller;

import com.example.common.Result;
import com.example.common.config.AdminAccess;
import com.example.exception.CustomException;
import com.example.vote.MemberSessions;
import com.example.vote.VoteMedia;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;

@RestController
public class VoteMediaController {
    private final VoteMedia media;
    private final MemberSessions sessions;

    public VoteMediaController(VoteMedia media, MemberSessions sessions) {
        this.media = media;
        this.sessions = sessions;
    }

    @PostMapping("/api/vote-media")
    public Result<VoteMedia.Asset> upload(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        Long owner = AdminAccess.isAdmin(request) ? null : sessions.require(request.getHeader("Authorization")).id;
        return Result.success(media.upload(file, owner));
    }

    @GetMapping("/api/vote-media/{id}")
    public ResponseEntity<Resource> download(@PathVariable String id, HttpServletRequest request) {
        MemberSessions.Member member = sessions.resolve(request.getHeader("Authorization"));
        VoteMedia.Download download;
        try {
            download = media.download(id, member == null ? null : member.id, AdminAccess.isAdmin(request));
        } catch (CustomException ex) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(download.asset.contentType))
                .body(download.resource);
    }
}
