package com.vocabarena.identity.jdbc;

import com.vocabarena.identity.Account;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AccountRepository {

    private static final RowMapper<Account> ROW = (rs, n) -> new Account(rs.getObject("id", UUID.class),
            rs.getString("login_name"), rs.getString("password_hash"), rs.getString("google_sub"),
            rs.getString("nickname"), rs.getString("avatar_key"));

    private final JdbcClient jdbc;

    public AccountRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Throws {@link org.springframework.dao.DuplicateKeyException} if the login name is taken. */
    public void insertLocal(UUID id, String loginName, String passwordHash, String nickname, String avatarKey) {
        jdbc.sql("""
                        INSERT INTO accounts (id, login_name, password_hash, nickname, avatar_key)
                        VALUES (:id, :login, :hash, :nick, :avatar)
                        """)
                .param("id", id).param("login", loginName).param("hash", passwordHash)
                .param("nick", nickname).param("avatar", avatarKey)
                .update();
    }

    /** Returns the account for this Google subject, creating it on first sign-in (safe under concurrent sign-ins). */
    public Account findOrCreateGoogle(String googleSub) {
        jdbc.sql("INSERT INTO accounts (id, google_sub) VALUES (:id, :sub) ON CONFLICT (google_sub) DO NOTHING")
                .param("id", UUID.randomUUID()).param("sub", googleSub)
                .update();
        return jdbc.sql("SELECT * FROM accounts WHERE google_sub = :sub").param("sub", googleSub)
                .query(ROW).single();
    }

    public Optional<Account> findByLoginName(String loginName) {
        return jdbc.sql("SELECT * FROM accounts WHERE login_name = :login").param("login", loginName)
                .query(ROW).optional();
    }

    public Optional<Account> findById(UUID id) {
        return jdbc.sql("SELECT * FROM accounts WHERE id = :id").param("id", id).query(ROW).optional();
    }

    public void updateProfile(UUID id, String nickname, String avatarKey) {
        jdbc.sql("UPDATE accounts SET nickname = :nick, avatar_key = :avatar WHERE id = :id")
                .param("nick", nickname).param("avatar", avatarKey).param("id", id)
                .update();
    }
}
