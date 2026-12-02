-- Optional one-time content refresh. Requires Flyway V2.
-- The recycle bin preserves all earlier polls, votes and announcements.
SET NAMES utf8mb4;
START TRANSACTION;
INSERT IGNORE INTO bfyp_vote_guard (name) VALUES ('showcase-content-v2');
SET @bfyp_refresh = ROW_COUNT();
SET @bfyp_now = FLOOR(UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000);

INSERT IGNORE INTO bfyp_removed_poll (poll_id, removed_at)
SELECT id, @bfyp_now FROM toupiaobiaoti_info WHERE @bfyp_refresh = 1;

INSERT IGNORE INTO bfyp_removed_notice (notice_id, removed_at)
SELECT id, @bfyp_now FROM xinwentongzhi_info WHERE @bfyp_refresh = 1;

INSERT INTO toupiaobiaoti_info (biaoti, status)
SELECT '毕业设计展位最想先体验什么？', '是' WHERE @bfyp_refresh = 1;
SET @bfyp_first = LAST_INSERT_ID();

INSERT INTO toupiaobiaoti_info (biaoti, status)
SELECT '班级合照哪个时段最合适？', '是' WHERE @bfyp_refresh = 1;
SET @bfyp_second = LAST_INSERT_ID();

INSERT INTO toupiaobiaoti_info (biaoti, status)
SELECT '下一场校园分享会，你想听什么？', '是' WHERE @bfyp_refresh = 1;
SET @bfyp_third = LAST_INSERT_ID();

INSERT INTO bfyp_poll (poll_id, draft_key, description, max_choices, anonymous, visibility, ends_at, published_at)
SELECT @bfyp_first, 'e2eab8b7-1c74-4dd7-9068-c065245a8211',
       '如果你只有十分钟参观毕业设计展，最想在哪个环节停留？最多选两项，投票后可看结果。',
       2, TRUE, 'AFTER_VOTE', @bfyp_now + 14 * 86400000, @bfyp_now WHERE @bfyp_refresh = 1
UNION ALL
SELECT @bfyp_second, 'c79b33a6-c00b-4a2d-b438-b2f4d5e88943',
       '请选择最方便参加的时间。最高票时段将作为安排合照的参考。',
       1, FALSE, 'PUBLIC', @bfyp_now + 10 * 86400000, @bfyp_now WHERE @bfyp_refresh = 1
UNION ALL
SELECT @bfyp_third, '0bac3c61-8ccb-4f20-a495-67b13df3ac52',
       '把你最感兴趣的两个主题投给我们。投票结束后将公开汇总。',
       2, TRUE, 'AFTER_CLOSE', @bfyp_now + 21 * 86400000, @bfyp_now WHERE @bfyp_refresh = 1;

INSERT INTO xuanxiang_info (biaotiID, xuanxiangmingcheng, addtime)
SELECT CAST(choice.poll_id AS CHAR), choice.label, CURRENT_DATE
FROM (
    SELECT @bfyp_first AS poll_id, 1 AS position, '上手体验投票小程序' AS label
    UNION ALL SELECT @bfyp_first, 2, '看现场功能演示'
    UNION ALL SELECT @bfyp_first, 3, '了解数据库和计票原理'
    UNION ALL SELECT @bfyp_first, 4, '交流项目选题和开发过程'
    UNION ALL SELECT @bfyp_second, 1, '周五 17:30'
    UNION ALL SELECT @bfyp_second, 2, '周六 10:00'
    UNION ALL SELECT @bfyp_second, 3, '周六 16:00'
    UNION ALL SELECT @bfyp_second, 4, '周日 14:00'
    UNION ALL SELECT @bfyp_third, 1, '从课堂作业到完整作品'
    UNION ALL SELECT @bfyp_third, 2, '校招面试与作品集'
    UNION ALL SELECT @bfyp_third, 3, '小程序的设计与发布'
    UNION ALL SELECT @bfyp_third, 4, '开源协作与代码评审'
) AS choice
WHERE @bfyp_refresh = 1
ORDER BY choice.poll_id, choice.position;

INSERT INTO xinwentongzhi_info (biaoti, zhaiyao, neirong, leibie, faburen, status, dianjilv)
SELECT '图文和视频投票使用说明', '投票介绍和每个选项都可以添加附件。',
       '<p>创建投票时，可为投票介绍和选项添加图片或 MP4 视频。先预览内容和选项，再发布并分享给参与者。</p>',
       '使用指南', 'BFYP 管理', '是', '0' WHERE @bfyp_refresh = 1
UNION ALL
SELECT '如何参与和查看投票结果', '每个账号每项投票可提交一次。',
       '<p>打开投票后先阅读选择上限与截止时间。结果按发起人设置呈现，匿名投票会隐藏参与者姓名。</p>',
       '使用指南', 'BFYP 管理', '是', '0' WHERE @bfyp_refresh = 1
UNION ALL
SELECT 'BFYP 投票广场更新', '毕业设计展、班级合照和校园分享会投票已上线。',
       '<p>今天上线了毕业设计展位体验、班级合照时间和校园分享会主题三项投票，欢迎选择你感兴趣的主题参与。</p>',
       '项目公告', 'BFYP 管理', '是', '0' WHERE @bfyp_refresh = 1;
COMMIT;
