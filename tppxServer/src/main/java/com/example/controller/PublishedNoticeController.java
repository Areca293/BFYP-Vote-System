package com.example.controller;

import com.example.common.Result;
import com.example.common.config.AdminAccess;
import com.example.entity.Account;
import com.example.service.Notices;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PublishedNoticeController {
    private final Notices notices;

    public PublishedNoticeController(Notices notices) {
        this.notices = notices;
    }

    @GetMapping("/notices")
    public Result<List<Map<String,Object>>> list() {
        return Result.success(notices.publicList());
    }

    @GetMapping("/notices/{id}")
    public Result<Map<String,Object>> detail(@PathVariable int id) {
        return Result.success(notices.publicDetail(id));
    }

    @GetMapping("/admin/notices")
    public Result<List<Map<String,Object>>> manageList(@RequestParam(defaultValue = "false") boolean removed,
            @RequestParam(defaultValue = "2147483648") long before, HttpServletRequest request) {
        AdminAccess.require(request);
        return Result.success(notices.manageList(removed, before));
    }

    @PostMapping("/admin/notices")
    public Result<Integer> create(@RequestBody Notices.Edit notice, HttpServletRequest request) {
        AdminAccess.require(request);
        Account admin = (Account) request.getSession(false).getAttribute("user");
        return Result.success(notices.create(notice, admin.getUsername()));
    }

    @PutMapping("/admin/notices/{id}")
    public Result edit(@PathVariable int id, @RequestBody Notices.Edit notice, HttpServletRequest request) {
        AdminAccess.require(request);
        notices.edit(id, notice);
        return Result.success();
    }

    @PostMapping("/admin/notices/{id}/publish")
    public Result publish(@PathVariable int id, HttpServletRequest request) {
        AdminAccess.require(request);
        notices.setPublished(id, true);
        return Result.success();
    }

    @PostMapping("/admin/notices/{id}/unpublish")
    public Result unpublish(@PathVariable int id, HttpServletRequest request) {
        AdminAccess.require(request);
        notices.setPublished(id, false);
        return Result.success();
    }

    @DeleteMapping("/admin/notices/{id}")
    public Result remove(@PathVariable int id, HttpServletRequest request) {
        AdminAccess.require(request);
        notices.setRemoved(id, true);
        return Result.success();
    }

    @PostMapping("/admin/notices/{id}/restore")
    public Result restore(@PathVariable int id, HttpServletRequest request) {
        AdminAccess.require(request);
        notices.setRemoved(id, false);
        return Result.success();
    }
}
