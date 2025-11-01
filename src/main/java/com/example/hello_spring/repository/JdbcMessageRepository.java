package com.example.hello_spring.repository;

import com.example.hello_spring.model.Message;
import com.example.hello_spring.model.User;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcMessageRepository {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Message> messageRowMapper = (rs, rowNum) -> {
        Message message = new Message();
        message.setId(rs.getLong("m.id"));
        message.setContent(rs.getString("m.content"));
        message.setAuthorId(rs.getLong("m.author_id"));
        message.setCreatedAt(rs.getTimestamp("m.created_at").toLocalDateTime());
        
        if (rs.getString("u.username") != null) {
            User author = new User();
            author.setId(rs.getLong("u.id"));
            author.setUsername(rs.getString("u.username"));
            author.setEmail(rs.getString("u.email"));
            author.setCreatedAt(rs.getTimestamp("u.created_at") != null ? 
                rs.getTimestamp("u.created_at").toLocalDateTime() : null);
            message.setAuthor(author);
        }
        
        return message;
    };

    public JdbcMessageRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Message save(Message message) {
        final String sql = "INSERT INTO messages (content, author_id) VALUES (?, ?)";
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, message.getContent());
            ps.setLong(2, message.getAuthorId());
            return ps;
        }, keyHolder);

        if (keyHolder.getKey() != null) {
            message.setId(keyHolder.getKey().longValue());
        }
        return message;
    }

    public void saveAll(List<Message> messages) {
        final String sql = "INSERT INTO messages (content, author_id) VALUES (?, ?)";
        
        jdbcTemplate.batchUpdate(sql, messages, messages.size(),
            (ps, message) -> {
                ps.setString(1, message.getContent());
                ps.setLong(2, message.getAuthorId());
            });
    }

    public Optional<Message> findById(Long id) {
        final String sql = """
            SELECT m.id, m.content, m.author_id, m.created_at, 
                   u.id as u_id, u.username, u.email, u.created_at as u_created_at
            FROM messages m
            LEFT JOIN users u ON m.author_id = u.id
            WHERE m.id = ?
            """;
        List<Message> results = jdbcTemplate.query(sql, messageRowMapper, id);
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    public List<Message> findLatest(int page, int size) {
        int offset = page * size;
        final String sql = """
            SELECT m.id, m.content, m.author_id, m.created_at, 
                   u.id as u_id, u.username, u.email, u.created_at as u_created_at
            FROM messages m
            LEFT JOIN users u ON m.author_id = u.id
            ORDER BY m.created_at DESC 
            LIMIT ? OFFSET ?
            """;
        return jdbcTemplate.query(sql, messageRowMapper, size, offset);
    }

    public List<Message> findByAuthorId(Long authorId, int page, int size) {
        int offset = page * size;
        final String sql = """
            SELECT m.id, m.content, m.author_id, m.created_at, 
                   u.id as u_id, u.username, u.email, u.created_at as u_created_at
            FROM messages m
            LEFT JOIN users u ON m.author_id = u.id
            WHERE m.author_id = ?
            ORDER BY m.created_at DESC 
            LIMIT ? OFFSET ?
            """;
        return jdbcTemplate.query(sql, messageRowMapper, authorId, size, offset);
    }

    public int deleteById(Long id) {
        final String sql = "DELETE FROM messages WHERE id = ?";
        return jdbcTemplate.update(sql, id);
    }

    public void clear() {
        final String sql = "DELETE FROM messages";
        jdbcTemplate.update(sql);
    }

    public long count() {
        final String sql = "SELECT COUNT(*) FROM messages";
        return jdbcTemplate.queryForObject(sql, Long.class);
    }

    public long countByAuthorId(Long authorId) {
        final String sql = "SELECT COUNT(*) FROM messages WHERE author_id = ?";
        return jdbcTemplate.queryForObject(sql, Long.class, authorId);
    }
}