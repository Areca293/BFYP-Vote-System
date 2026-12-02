package com.example.vote;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static com.example.vote.VoteRules.*;

@Service
public class Polls {
    private static final String POLLS = "SELECT t.id,t.biaoti,t.status,UNIX_TIMESTAMP(t.addtime)*1000 AS created_at,p.*,r.removed_at "
            + "FROM toupiaobiaoti_info t LEFT JOIN bfyp_poll p ON p.poll_id=t.id "
            + "LEFT JOIN bfyp_removed_poll r ON r.poll_id=t.id ";
    private static final TypeReference<List<Integer>> LEGACY_IDS = new TypeReference<List<Integer>>() {};
    private final JdbcTemplate db;
    private final ObjectMapper json;
    private final VoteMedia media;

    public Polls(JdbcTemplate db, ObjectMapper json, VoteMedia media) {
        this.db = db;
        this.json = json;
        this.media = media;
    }

    private static final class Poll {
        int id;
        String title;
        String description;
        String legacyStatus;
        long createdAt;
        boolean removed;
        Long owner;
        Long startsAt;
        Long endsAt;
        Long publishedAt;
        Long closedAt;
        int maximum;
        boolean anonymous;
        Visibility visibility;

        boolean legacy() {
            return endsAt == null;
        }

        State state(long now) {
            return legacy() ? State.CLOSED : VoteRules.state(publishedAt, startsAt, closedAt, endsAt, now);
        }

        boolean manager(Long member, boolean admin) {
            return admin || (owner != null && owner.equals(member));
        }
    }

    private static final RowMapper<Poll> POLL = (rs, row) -> {
        Poll poll = new Poll();
        poll.id = rs.getInt("id");
        poll.title = rs.getString("biaoti");
        poll.legacyStatus = rs.getString("status");
        poll.createdAt = rs.getLong("created_at");
        poll.removed = nullableLong(rs, "removed_at") != null;
        poll.description = rs.getString("description");
        poll.owner = nullableLong(rs, "owner_id");
        poll.startsAt = nullableLong(rs, "starts_at");
        poll.endsAt = nullableLong(rs, "ends_at");
        poll.publishedAt = nullableLong(rs, "published_at");
        poll.closedAt = nullableLong(rs, "closed_at");
        poll.maximum = rs.getInt("max_choices");
        poll.anonymous = poll.legacy() || rs.getBoolean("anonymous");
        poll.visibility = poll.legacy() ? Visibility.PUBLIC : Visibility.valueOf(rs.getString("visibility"));
        return poll;
    };

    private static Long nullableLong(ResultSet row, String column) throws SQLException {
        long value = row.getLong(column);
        return row.wasNull() ? null : value;
    }

    public static final class Summary {
        public final int id;
        public final String title;
        public final State state;
        public final long createdAt;
        public final Long startsAt;
        public final Long endsAt;
        public final int maxChoices;
        public final boolean legacy;
        public final boolean removed;
        public final boolean anonymous;

        Summary(Poll poll, long now) {
            id = poll.id;
            title = poll.title;
            state = poll.state(now);
            createdAt = poll.createdAt;
            startsAt = poll.startsAt;
            endsAt = poll.endsAt;
            maxChoices = poll.maximum;
            legacy = poll.legacy();
            removed = poll.removed;
            anonymous = poll.anonymous;
        }
    }

    public static final class Page {
        public final List<Summary> items;
        public final boolean hasMore;

        Page(List<Summary> items, int size) {
            hasMore = items.size() > size;
            this.items = hasMore ? items.subList(0, size) : items;
        }
    }

    public static final class Option {
        public final int id;
        public final String text;
        public VoteMedia.Asset media;
        public Long votes;
        public BigDecimal percentage;
        public boolean leading;

        Option(int id, String text) {
            this.id = id;
            this.text = text;
        }
    }

    public static final class Detail {
        public final Summary poll;
        public final String description;
        public final Visibility visibility;
        public final List<Option> options;
        public final List<VoteMedia.Asset> media;
        public final Set<Integer> selected;
        public final boolean manage;
        public final boolean memberAuthenticated;
        public final boolean canVote;
        public final boolean resultsVisible;
        public Long ballots;
        public Long selections;
        public List<String> voters;

        Detail(Poll poll, long now, List<Option> options, List<VoteMedia.Asset> media,
               Set<Integer> selected, boolean manage, Long member) {
            this.poll = new Summary(poll, now);
            description = poll.description;
            visibility = poll.visibility;
            this.options = options;
            this.media = media;
            this.selected = selected;
            this.manage = manage;
            memberAuthenticated = member != null;
            canVote = memberAuthenticated && !poll.removed && this.poll.state == State.OPEN && selected.isEmpty();
            resultsVisible = visible(visibility, this.poll.state, manage, !selected.isEmpty());
        }
    }

    public Page list(String scope, String filter, long before, Long member, boolean admin) {
        long now = System.currentTimeMillis();
        List<Object> args = new ArrayList<>();
        StringBuilder where = new StringBuilder("WHERE t.id < ? ");
        args.add(before);
        switch (scope) {
            case "mine":
                where.append("AND p.owner_id=? ");
                args.add(member);
                break;
            case "voted":
                where.append("AND EXISTS (SELECT 1 FROM bfyp_ballot b WHERE b.poll_id=t.id AND b.member_id=?) ");
                args.add(member);
                break;
            case "admin":
                if (!admin) throw error("FORBIDDEN", "需要管理员权限");
                break;
            case "public":
                where.append("AND (p.published_at IS NOT NULL OR (p.poll_id IS NULL AND t.status='是')) ");
                break;
            default:
                throw error("INVALID_SCOPE", "投票列表类型无效");
        }
        boolean removed = "removed".equals(filter);
        if (removed && !"admin".equals(scope)) throw error("INVALID_FILTER", "投票筛选条件无效");
        where.append(removed ? "AND r.poll_id IS NOT NULL " : "AND r.poll_id IS NULL ");
        switch (filter) {
            case "open":
                where.append("AND p.published_at IS NOT NULL AND p.closed_at IS NULL AND p.ends_at>? "
                        + "AND (p.starts_at IS NULL OR p.starts_at<=?) ");
                args.add(now);
                args.add(now);
                break;
            case "closed":
                where.append("AND (p.poll_id IS NULL OR (p.published_at IS NOT NULL "
                        + "AND (p.closed_at IS NOT NULL OR p.ends_at<=?))) ");
                args.add(now);
                break;
            case "all":
            case "removed":
                break;
            default:
                throw error("INVALID_FILTER", "投票筛选条件无效");
        }
        List<Summary> items = db.query(POLLS + where + "ORDER BY t.id DESC LIMIT 21",
                (rs, row) -> new Summary(POLL.mapRow(rs, row), now), args.toArray());
        return new Page(items, 20);
    }

    @Transactional(readOnly = true)
    public Detail detail(int id, Long member, boolean admin) {
        return view(find(id, false), member, admin, System.currentTimeMillis());
    }

    @Transactional
    public Detail create(Draft draft, Long member, boolean admin) {
        try {
            if (draft.draftKey == null || !UUID.fromString(draft.draftKey).toString().equals(draft.draftKey)) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException ex) {
            throw error("INVALID_DRAFT", "草稿编号无效");
        }
        db.queryForObject("SELECT name FROM bfyp_vote_guard WHERE name='drafts' FOR UPDATE", String.class);
        long now = System.currentTimeMillis();
        List<Poll> preceding = db.query(POLLS + " WHERE p.draft_key=?", POLL, draft.draftKey);
        if (!preceding.isEmpty()) {
            Poll poll = preceding.get(0);
            if (!Objects.equals(poll.owner, member)) throw error("FORBIDDEN", "无权修改此投票");
            return view(poll, member, admin, now);
        }
        draft.validate(now);
        db.update("INSERT INTO toupiaobiaoti_info (biaoti,status) VALUES (?,'否')", draft.title);
        int id = db.queryForObject("SELECT LAST_INSERT_ID()", Integer.class);
        db.update("INSERT INTO bfyp_poll (poll_id,owner_id,draft_key,description,max_choices,anonymous,"
                        + "visibility,starts_at,ends_at) VALUES (?,?,?,?,?,?,?,?,?)",
                id, member, draft.draftKey, draft.description, draft.maxChoices, draft.anonymous,
                draft.visibility.name(), draft.startsAt, draft.endsAt);
        replaceOptions(id, draft.options);
        media.replace(id, draft, member, admin);
        return view(find(id, false), member, admin, now);
    }

    @Transactional
    public Detail edit(int id, Draft draft, Long member, boolean admin) {
        Poll poll = lockManaged(id, member, admin);
        long now = System.currentTimeMillis();
        if (poll.state(now) != State.DRAFT) throw error("NOT_DRAFT", "仅草稿可以编辑");
        draft.validate(now);
        db.update("UPDATE toupiaobiaoti_info SET biaoti=? WHERE id=?", draft.title, id);
        db.update("UPDATE bfyp_poll SET description=?,max_choices=?,anonymous=?,visibility=?,starts_at=?,ends_at=? "
                + "WHERE poll_id=?", draft.description, draft.maxChoices, draft.anonymous,
                draft.visibility.name(), draft.startsAt, draft.endsAt, id);
        replaceOptions(id, draft.options);
        media.replace(id, draft, member, admin);
        return view(find(id, false), member, admin, now);
    }

    @Transactional
    public Detail publish(int id, Long member, boolean admin) {
        Poll poll = lockManaged(id, member, admin);
        long now = System.currentTimeMillis();
        if (poll.publishedAt == null) {
            if (poll.endsAt <= now) throw error("INVALID_DRAFT", "截止时间已过，请先更新草稿");
            db.update("UPDATE bfyp_poll SET published_at=? WHERE poll_id=?", now, id);
            db.update("UPDATE toupiaobiaoti_info SET status='是' WHERE id=?", id);
            poll.publishedAt = now;
        }
        return view(poll, member, admin, now);
    }

    @Transactional
    public Detail close(int id, Long member, boolean admin) {
        Poll poll = lockManaged(id, member, admin);
        long now = System.currentTimeMillis();
        State state = poll.state(now);
        if (state == State.DRAFT) throw error("NOT_PUBLISHED", "请先发布投票");
        if (state != State.CLOSED) {
            db.update("UPDATE bfyp_poll SET closed_at=? WHERE poll_id=?", now, id);
            poll.closedAt = now;
        }
        return view(poll, member, admin, now);
    }

    @Transactional
    public Detail vote(int id, List<Integer> submitted, long member) {
        Poll poll = find(id, true);
        long now = System.currentTimeMillis();
        if (poll.removed || poll.state(now) == State.DRAFT) throw missing();
        Set<Integer> previous = selected(id, member);
        if (!previous.isEmpty()) {
            if (submitted != null && submitted.size() == previous.size()
                    && previous.equals(new HashSet<>(submitted))) {
                return view(poll, member, false, now);
            }
            throw error("ALREADY_VOTED", "此投票已提交，每个账号只能投一次");
        }
        if (poll.state(now) != State.OPEN) throw error("POLL_NOT_OPEN", "投票未开始或已经截止");
        Set<Integer> available = options(id).stream().map(option -> option.id).collect(Collectors.toSet());
        Set<Integer> chosen = choices(submitted, available, poll.maximum);
        db.update("INSERT INTO bfyp_ballot (poll_id,member_id,submitted_at) VALUES (?,?,?)", id, member, now);
        long ballot = db.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        List<Object[]> rows = chosen.stream().map(option -> new Object[]{ballot, option}).collect(Collectors.toList());
        db.batchUpdate("INSERT INTO bfyp_ballot_choice (ballot_id,option_id) VALUES (?,?)", rows);
        return view(poll, member, false, now);
    }

    @Transactional
    public void setRemoved(int id, boolean removed) {
        find(id, true);
        if (removed) {
            db.update("INSERT IGNORE INTO bfyp_removed_poll (poll_id,removed_at) VALUES (?,?)",
                    id, System.currentTimeMillis());
        } else {
            db.update("DELETE FROM bfyp_removed_poll WHERE poll_id=?", id);
        }
    }

    private Poll find(int id, boolean lock) {
        // Every mutation obtains the same parent row lock before reading any ballot or option.
        if (lock && db.query("SELECT id FROM toupiaobiaoti_info WHERE id=? FOR UPDATE",
                (rs, row) -> rs.getInt(1), id).isEmpty()) throw missing();
        return db.query(POLLS + "WHERE t.id=?", POLL, id).stream().findFirst().orElseThrow(Polls::missing);
    }

    private Poll lockManaged(int id, Long member, boolean admin) {
        Poll poll = find(id, true);
        if (poll.removed) {
            if (!admin) throw missing();
            throw error("POLL_REMOVED", "请先恢复已移除的投票");
        }
        if (!poll.manager(member, admin)) {
            if (poll.publishedAt == null && !poll.legacy()) throw missing();
            throw error("FORBIDDEN", "无权修改此投票");
        }
        if (poll.legacy()) throw error("ARCHIVED_POLL", "历史投票已归档，可查阅结果");
        return poll;
    }

    private static com.example.exception.CustomException missing() {
        return error("POLL_NOT_FOUND", "投票不存在或尚未发布");
    }

    private void replaceOptions(int id, List<String> options) {
        String pollId = Integer.toString(id);
        db.update("DELETE FROM xuanxiang_info WHERE biaotiID=?", pollId);
        List<Object[]> rows = options.stream().map(option -> new Object[]{pollId, option}).collect(Collectors.toList());
        db.batchUpdate("INSERT INTO xuanxiang_info (biaotiID,xuanxiangmingcheng,addtime) VALUES (?,?,CURRENT_DATE)", rows);
    }

    private List<Option> options(int id) {
        return db.query("SELECT id,xuanxiangmingcheng FROM xuanxiang_info WHERE biaotiID=? ORDER BY id",
                (rs, row) -> new Option(rs.getInt(1), rs.getString(2)), Integer.toString(id));
    }

    private Set<Integer> selected(int id, long member) {
        return new java.util.LinkedHashSet<>(db.queryForList(
                "SELECT c.option_id FROM bfyp_ballot b JOIN bfyp_ballot_choice c ON c.ballot_id=b.id "
                        + "WHERE b.poll_id=? AND b.member_id=? ORDER BY c.option_id", Integer.class, id, member));
    }

    private Detail view(Poll poll, Long member, boolean admin, long now) {
        boolean manage = poll.manager(member, admin);
        if ((poll.removed && !admin)
                || (!manage && (poll.state(now) == State.DRAFT || (poll.legacy() && !"是".equals(poll.legacyStatus))))) {
            throw missing();
        }
        List<Option> options = options(poll.id);
        Set<Integer> selected = member == null || poll.legacy() ? Collections.emptySet() : selected(poll.id, member);
        List<VoteMedia.Asset> attachments = new ArrayList<>();
        if (!poll.legacy()) {
            for (VoteMedia.Attachment attachment : media.list(poll.id)) {
                if (attachment.slot == VoteMedia.POLL_SLOT) attachments.add(attachment.asset);
                else if (attachment.slot >= 0 && attachment.slot < options.size()) {
                    options.get(attachment.slot).media = attachment.asset;
                }
            }
        }
        Detail detail = new Detail(poll, now, options, attachments, selected, manage, member);
        if (!detail.resultsVisible) return detail;

        Map<Integer, Long> counts = new LinkedHashMap<>();
        options.forEach(option -> counts.put(option.id, 0L));
        detail.ballots = poll.legacy() ? countLegacy(poll.id, counts) : countBallots(poll.id, counts);
        detail.selections = counts.values().stream().mapToLong(Long::longValue).sum();
        long maximum = counts.values().stream().mapToLong(Long::longValue).max().orElse(0);
        for (Option option : options) {
            option.votes = counts.get(option.id);
            option.percentage = detail.selections == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(option.votes)
                    .movePointRight(2).divide(BigDecimal.valueOf(detail.selections), 1, RoundingMode.HALF_UP);
            option.leading = maximum > 0 && option.votes == maximum;
        }
        if (!poll.anonymous) {
            detail.voters = db.queryForList("SELECT COALESCE(y.name,'已注销账号') FROM bfyp_ballot b "
                    + "LEFT JOIN yonghu y ON y.id=b.member_id WHERE b.poll_id=? ORDER BY b.id LIMIT 50",
                    String.class, poll.id);
        }
        return detail;
    }

    private long countBallots(int id, Map<Integer,Long> counts) {
        return db.query("SELECT b.id,c.option_id FROM bfyp_ballot b JOIN bfyp_ballot_choice c ON c.ballot_id=b.id "
                + "WHERE b.poll_id=?", rs -> {
            Set<Long> ballots = new HashSet<>();
            while (rs.next()) {
                ballots.add(rs.getLong(1));
                counts.computeIfPresent(rs.getInt(2), (option, count) -> count + 1);
            }
            return (long) ballots.size();
        }, id);
    }

    private long countLegacy(int id, Map<Integer,Long> counts) {
        return db.query("SELECT biaotiID,userAnswer FROM user_answer_info "
                + "WHERE JSON_CONTAINS(IF(JSON_VALID(biaotiID),biaotiID,'[]'),?)",
                rs -> {
                    long ballots = 0;
                    while (rs.next()) {
                        Set<Integer> valid = new HashSet<>();
                        try {
                            List<Integer> questions = json.readValue(rs.getString(1), LEGACY_IDS);
                            List<Integer> answers = json.readValue(rs.getString(2), LEGACY_IDS);
                            if (questions == null || answers == null || questions.size() != answers.size()) continue;
                            for (int i = 0; i < questions.size(); i++) {
                                if (Objects.equals(id, questions.get(i)) && counts.containsKey(answers.get(i))) {
                                    valid.add(answers.get(i));
                                }
                            }
                        } catch (IOException | IllegalArgumentException ignored) {
                            // Malformed historical rows remain in the original table for inspection.
                        }
                        if (!valid.isEmpty()) ballots++;
                        valid.forEach(option -> counts.computeIfPresent(option, (key, count) -> count + 1));
                    }
                    return ballots;
                }, Integer.toString(id));
    }
}
