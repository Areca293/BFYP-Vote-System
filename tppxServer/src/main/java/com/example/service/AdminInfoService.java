package com.example.service;

import cn.hutool.core.collection.CollectionUtil;
import com.example.dao.AdminInfoDao;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import com.example.entity.AdminInfo;
import com.example.exception.CustomException;
import com.example.common.ResultCode;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.example.common.PasswordHashes;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;

@Service
public class AdminInfoService {

    @Resource
    private AdminInfoDao adminInfoDao;

    @Resource
    private JdbcTemplate db;

    @Value("${BFYP_ADMIN_SETUP_TOKEN:}")
    private String setupToken;

    @Transactional
    public AdminInfo provision(AdminInfo info, String token) {
        if (setupToken.length() < 24 || token == null || !MessageDigest.isEqual(
                setupToken.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) {
            throw new CustomException("FORBIDDEN", "管理员初始化需要有效的设置令牌");
        }
        db.queryForObject("SELECT name FROM bfyp_vote_guard WHERE name='accounts' FOR UPDATE", String.class);
        if (db.queryForObject("SELECT COUNT(*) FROM admin_info WHERE level='管理员'", Long.class) != 0) {
            throw new CustomException("FORBIDDEN", "管理员已初始化");
        }
        info.setLevel("管理员");
        return add(info);
    }

    public AdminInfo add(AdminInfo adminInfo) {
        List<Long> fileList = adminInfo.getFileList();
        if (!CollectionUtil.isEmpty(fileList)) {
            adminInfo.setFileIds(fileList.toString());
        }
        // 唯一校验
        int count = adminInfoDao.checkRepeat("username", adminInfo.getUsername(), null);
        if (count > 0) {
            throw new CustomException("1001", "用户名\"" + adminInfo.getUsername() + "\"已存在");
        }
        if (!PasswordHashes.validForNewPassword(adminInfo.getMima())) {
            throw new CustomException("INVALID_ACCOUNT", "密码至少 8 字符且不超过 72 字节");
        }
        adminInfo.setMima(PasswordHashes.hash(adminInfo.getMima()));
        adminInfoDao.insertSelective(adminInfo);
        return adminInfo;
    }

    public void delete(Long id) {
        adminInfoDao.deleteByPrimaryKey(id);
    }

    public void update(AdminInfo adminInfo) {
        if (adminInfo.getMima() != null) {
            if (!PasswordHashes.validForNewPassword(adminInfo.getMima())) {
                throw new CustomException("INVALID_ACCOUNT", "密码至少 8 字符且不超过 72 字节");
            }
            adminInfo.setMima(PasswordHashes.hash(adminInfo.getMima()));
        }
        adminInfoDao.updateByPrimaryKeySelective(adminInfo);
    }

    public AdminInfo findById(Long id) {
        return adminInfoDao.selectByPrimaryKey(id);
    }

    public List<AdminInfo> findAll() {
        return adminInfoDao.findByNickName("all");
    }

    public PageInfo<AdminInfo> findPage(String nickName, Integer pageNum, Integer pageSize, HttpServletRequest request) {
        PageHelper.startPage(pageNum, pageSize);
        List<AdminInfo> all = adminInfoDao.findByNickName(nickName);
        return PageInfo.of(all);
    }

    public AdminInfo findByUserName(String username) {
        return adminInfoDao.findByUsername(username);
    }

    public AdminInfo login(String username, String mima) {
        AdminInfo adminInfo = adminInfoDao.findByUsername(username);
        if (adminInfo == null || !"管理员".equals(adminInfo.getLevel())
                || !PasswordHashes.matches(mima, adminInfo.getMima())) {
            throw new CustomException(ResultCode.USER_ACCOUNT_ERROR);
        }
        String prior = adminInfo.getMima();
        if (PasswordHashes.legacy(prior) && PasswordHashes.fitsBcrypt(mima)) {
            String hash = PasswordHashes.hash(mima);
            db.update("UPDATE admin_info SET mima=? WHERE id=? AND mima=?", hash, adminInfo.getId(), prior);
            adminInfo.setMima(hash);
        }
        return adminInfo;
    }

    public void update2(AdminInfo adminInfo) {
        List<Long> fileList = adminInfo.getFileList();
        if (!CollectionUtil.isEmpty(fileList)) {
            adminInfo.setFileIds(fileList.toString());
        }
        if (StringUtils.isEmpty(adminInfo.getMima())) adminInfo.setMima(null);
        update(adminInfo);
    }
}
