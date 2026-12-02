package com.example.controller;

import com.example.common.Result;
import com.example.vote.MemberSessions;
import com.example.vote.WechatProfiles;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/members/wechat")
public class WechatProfileController {
    private final MemberSessions sessions;
    private final WechatProfiles profiles;

    public WechatProfileController(MemberSessions sessions, WechatProfiles profiles) {
        this.sessions = sessions;
        this.profiles = profiles;
    }

    public static final class Edit {
        public String nickname;
    }

    @PostMapping(value = "/profile", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Result<MemberSessions.Member> updateNickname(@RequestHeader(value = "Authorization", required = false)
            String token, @RequestBody Edit edit) {
        profiles.update(sessions.require(token), edit.nickname, null);
        return Result.success(sessions.require(token));
    }

    @PostMapping(value = "/profile", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<MemberSessions.Member> updateAvatar(@RequestHeader(value = "Authorization", required = false)
            String token, @RequestParam(required = false) String nickname, @RequestParam("file") MultipartFile file) {
        profiles.update(sessions.require(token), nickname, file);
        return Result.success(sessions.require(token));
    }

    @GetMapping("/avatar")
    public ResponseEntity<byte[]> avatar(@RequestHeader(value = "Authorization", required = false) String token) {
        WechatProfiles.Avatar avatar = profiles.avatar(sessions.resolve(token));
        if (avatar == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(avatar.contentType))
                .body(avatar.bytes);
    }
}
