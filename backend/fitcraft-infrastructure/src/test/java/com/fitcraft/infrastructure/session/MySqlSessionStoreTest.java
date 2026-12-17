package com.fitcraft.infrastructure.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fitcraft.application.identity.SessionTicket;
import com.fitcraft.infrastructure.persistence.identity.UserSessionMapper;
import com.fitcraft.infrastructure.persistence.identity.UserSessionRow;
import com.mybatisflex.core.query.QueryWrapper;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link MySqlSessionStore} 会话签发、解析与吊销测试.
 *
 * @author wbh.
 * @since 2026/12/18 00:47:31.
 */
@ExtendWith(MockitoExtension.class)
class MySqlSessionStoreTest {

  /** 固定的当前时间. */
  private static final Instant NOW = Instant.parse("2026-12-05T01:00:00Z");

  /** 会话有效期，与默认配置一致. */
  private static final Duration TTL = Duration.ofDays(7);

  /** 测试用户 id. */
  private static final Long USER_ID = 10L;

  /** 测试用令牌. */
  private static final String TOKEN = "token-1";

  /** user_session Mapper. */
  @Mock private UserSessionMapper userSessionMapper;

  /** 被测会话存储. */
  private MySqlSessionStore sessionStore;

  /** 组装被测对象并固定时钟. */
  @BeforeEach
  void setUp() {
    sessionStore =
        new MySqlSessionStore(
            userSessionMapper, new SessionProperties(TTL), Clock.fixed(NOW, ZoneOffset.UTC));
  }

  /** 签发会话时库里只存令牌摘要，并按有效期写入过期时刻. */
  @Test
  void create_newSession_storesOnlyTokenHashWithExpiry() {
    SessionTicket ticket = sessionStore.create(USER_ID);

    ArgumentCaptor<UserSessionRow> saved = ArgumentCaptor.forClass(UserSessionRow.class);
    verify(userSessionMapper).insertSelective(saved.capture());
    UserSessionRow row = saved.getValue();
    assertThat(row.getTokenHash())
        .hasSize(64)
        .isEqualTo(MySqlSessionStore.hash(ticket.token()))
        .isNotEqualTo(ticket.token());
    assertThat(row.getUserId()).isEqualTo(USER_ID);
    assertThat(row.getExpiresAt()).isEqualTo(NOW.plus(TTL));
    assertThat(ticket.expiresInSeconds()).isEqualTo(TTL.toSeconds());
  }

  /** 签发会话时顺带删除该用户名下已过期的会话，不影响其他用户. */
  @Test
  void create_newSession_purgesExpiredSessionsOfSameUser() {
    sessionStore.create(USER_ID);

    String sql = capturedDeleteSql();
    assertThat(sql).contains("`user_id` = 10").contains("`expires_at` <=");
  }

  /** 有效会话解析出所属用户. */
  @Test
  void findUserId_activeSession_returnsUserId() {
    UserSessionRow row = new UserSessionRow();
    row.setUserId(USER_ID);
    when(userSessionMapper.selectOneByQuery(any())).thenReturn(row);

    Optional<Long> result = sessionStore.findUserId(TOKEN);

    assertThat(result).contains(USER_ID);
  }

  /** 令牌不存在或已过期（查询无结果）时解析为空. */
  @Test
  void findUserId_unknownOrExpiredToken_returnsEmpty() {
    when(userSessionMapper.selectOneByQuery(any())).thenReturn(null);

    Optional<Long> result = sessionStore.findUserId(TOKEN);

    assertThat(result).isEmpty();
  }

  /** 解析令牌时按摘要查找，并且只认过期时刻晚于当前时间的会话. */
  @Test
  void findUserId_anyToken_queriesUnexpiredSessionByHash() {
    sessionStore.findUserId(TOKEN);

    ArgumentCaptor<QueryWrapper> query = ArgumentCaptor.forClass(QueryWrapper.class);
    verify(userSessionMapper).selectOneByQuery(query.capture());
    assertThat(query.getValue().toSQL())
        .contains(MySqlSessionStore.hash(TOKEN))
        .contains("`expires_at` >")
        .doesNotContain(TOKEN + "'");
  }

  /** 吊销令牌按摘要删除对应会话. */
  @Test
  void revoke_token_deletesByTokenHash() {
    sessionStore.revoke(TOKEN);

    String sql = capturedDeleteSql();
    assertThat(sql).contains("`token_hash` = '" + MySqlSessionStore.hash(TOKEN) + "'");
  }

  /**
   * 取出传给 deleteByQuery 的条件并渲染为 SQL.
   *
   * @return 删除语句的 SQL 文本.
   */
  private String capturedDeleteSql() {
    ArgumentCaptor<QueryWrapper> query = ArgumentCaptor.forClass(QueryWrapper.class);
    verify(userSessionMapper).deleteByQuery(query.capture());
    return query.getValue().toSQL();
  }
}
