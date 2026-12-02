package com.example.controller;

import com.example.common.Result;
import com.example.common.config.AdminAccess;
import com.example.vote.MemberSessions;
import com.example.vote.MemberSessions.Member;
import com.example.vote.Polls;
import com.example.vote.WechatCodeExchange;
import com.example.vote.VoteRules.Draft;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

@RestController
@RequestMapping("/api")
public class VoteController {
    private final MemberSessions sessions;
    private final Polls polls;
    private final WechatCodeExchange wechat;

    public VoteController(MemberSessions sessions, Polls polls, WechatCodeExchange wechat) {
        this.sessions = sessions;
        this.polls = polls;
        this.wechat = wechat;
    }

    public static final class Credentials {
        public String name;
        public String password;
    }

    public static final class WechatLogin {
        public String code;
    }

    public static final class Ballot {
        public List<Integer> optionIds;
    }

    @GetMapping("/votes/health")
    public Result health() {
        return Result.success();
    }

    @PostMapping("/members/register")
    public Result<MemberSessions.Login> register(@RequestBody Credentials credentials) {
        return Result.success(sessions.register(credentials.name, credentials.password));
    }

    @PostMapping("/members/login")
    public Result<MemberSessions.Login> login(@RequestBody Credentials credentials) {
        return Result.success(sessions.login(credentials.name, credentials.password));
    }

    @PostMapping("/members/wechat")
    public Result<MemberSessions.Login> wechatLogin(@RequestBody WechatLogin request) {
        return Result.success(sessions.loginWithWechat(wechat.exchange(request.code)));
    }

    @GetMapping("/members/me")
    public Result<Member> me(HttpServletRequest request) {
        return Result.success(sessions.require(token(request)));
    }

    @PostMapping("/members/logout")
    public Result logout(HttpServletRequest request) {
        sessions.logout(token(request));
        return Result.success();
    }

    @GetMapping("/votes")
    public Result<Polls.Page> list(@RequestParam(defaultValue = "public") String scope,
                                   @RequestParam(defaultValue = "all") String filter,
                                   @RequestParam(defaultValue = "2147483648") long before,
                                   HttpServletRequest request) {
        boolean personal = "mine".equals(scope) || "voted".equals(scope);
        Long member = personal ? sessions.require(token(request)).id : null;
        return Result.success(polls.list(scope, filter, before, member, AdminAccess.isAdmin(request)));
    }

    @GetMapping("/votes/{id}")
    public Result<Polls.Detail> detail(@PathVariable int id, HttpServletRequest request) {
        Member member = sessions.resolve(token(request));
        return Result.success(polls.detail(id, member == null ? null : member.id, AdminAccess.isAdmin(request)));
    }

    @PostMapping("/votes")
    public Result<Polls.Detail> create(@RequestBody Draft draft, HttpServletRequest request) {
        boolean admin = AdminAccess.isAdmin(request);
        return Result.success(polls.create(draft, manager(request, admin), admin));
    }

    @PutMapping("/votes/{id}")
    public Result<Polls.Detail> edit(@PathVariable int id, @RequestBody Draft draft, HttpServletRequest request) {
        boolean admin = AdminAccess.isAdmin(request);
        return Result.success(polls.edit(id, draft, manager(request, admin), admin));
    }

    @PostMapping("/votes/{id}/publish")
    public Result<Polls.Detail> publish(@PathVariable int id, HttpServletRequest request) {
        boolean admin = AdminAccess.isAdmin(request);
        return Result.success(polls.publish(id, manager(request, admin), admin));
    }

    @PostMapping("/votes/{id}/close")
    public Result<Polls.Detail> close(@PathVariable int id, HttpServletRequest request) {
        boolean admin = AdminAccess.isAdmin(request);
        return Result.success(polls.close(id, manager(request, admin), admin));
    }

    @PostMapping("/votes/{id}/ballots")
    public Result<Polls.Detail> vote(@PathVariable int id, @RequestBody Ballot ballot, HttpServletRequest request) {
        return Result.success(polls.vote(id, ballot.optionIds, sessions.require(token(request)).id));
    }

    @DeleteMapping("/votes/{id}")
    public Result remove(@PathVariable int id, HttpServletRequest request) {
        AdminAccess.require(request);
        polls.setRemoved(id, true);
        return Result.success();
    }

    @PostMapping("/votes/{id}/restore")
    public Result restore(@PathVariable int id, HttpServletRequest request) {
        AdminAccess.require(request);
        polls.setRemoved(id, false);
        return Result.success();
    }

    private Long manager(HttpServletRequest request, boolean admin) {
        return admin ? null : sessions.require(token(request)).id;
    }

    private String token(HttpServletRequest request) {
        return request.getHeader("Authorization");
    }
}
