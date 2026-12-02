package com.example.vote;

import com.example.exception.CustomException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public final class VoteRules {
    public enum Visibility { PUBLIC, AFTER_VOTE, AFTER_CLOSE, OWNER }
    public enum State { DRAFT, SCHEDULED, OPEN, CLOSED }

    public static final class Draft {
        public String draftKey;
        public String title;
        public String description;
        public List<String> options;
        public List<String> mediaIds;
        public List<String> optionMediaIds;
        public Integer maxChoices;
        public Boolean anonymous;
        public Visibility visibility;
        public Long startsAt;
        public Long endsAt;

        void validate(long now) {
            title = clean(title);
            description = clean(description);
            if (title.isEmpty() || title.length() > 50 || description.length() > 1000) {
                throw error("INVALID_DRAFT", "标题须为 1–50 字，说明最多 1000 字");
            }
            if (options == null || options.size() < 2 || options.size() > 20) {
                throw error("INVALID_DRAFT", "请填写 2–20 个选项");
            }
            List<String> cleaned = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (String option : options) {
                String text = clean(option);
                if (text.isEmpty() || text.length() > 50 || !seen.add(text.toLowerCase(Locale.ROOT))) {
                    throw error("INVALID_DRAFT", "选项须为 1–50 字且不能重复");
                }
                cleaned.add(text);
            }
            options = cleaned;
            if (maxChoices == null || maxChoices < 1 || maxChoices > options.size()
                    || anonymous == null || visibility == null) {
                throw error("INVALID_DRAFT", "请检查可选项数量、匿名和结果设置");
            }
            if (endsAt == null || endsAt <= now || (startsAt != null && startsAt >= endsAt)) {
                throw error("INVALID_DRAFT", "截止时间须晚于当前时间和开始时间");
            }
        }
    }

    static State state(Long published, Long starts, Long closed, long ends, long now) {
        if (published == null) return State.DRAFT;
        if (closed != null || now >= ends) return State.CLOSED;
        return starts != null && now < starts ? State.SCHEDULED : State.OPEN;
    }

    static boolean visible(Visibility visibility, State state, boolean manager, boolean voted) {
        if (state == State.DRAFT) return false;
        return manager || visibility == Visibility.PUBLIC
                || (visibility == Visibility.AFTER_VOTE && voted)
                || (visibility == Visibility.AFTER_CLOSE && state == State.CLOSED);
    }

    static Set<Integer> choices(List<Integer> submitted, Set<Integer> available, int maximum) {
        if (submitted == null || submitted.isEmpty() || submitted.size() > maximum) {
            throw error("INVALID_CHOICES", "请按投票规则选择选项");
        }
        Set<Integer> chosen = new HashSet<>(submitted);
        if (chosen.size() != submitted.size() || chosen.contains(null) || !available.containsAll(chosen)) {
            throw error("INVALID_CHOICES", "选项无效，请刷新投票后重试");
        }
        return chosen;
    }

    private static String clean(String value) {
        return Objects.toString(value, "").trim();
    }

    static CustomException error(String code, String message) {
        return new CustomException(code, message);
    }

    private VoteRules() {}
}
