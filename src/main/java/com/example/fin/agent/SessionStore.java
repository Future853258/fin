package com.example.fin.agent;


import com.example.fin.agent.dto.ChatMessage;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 会话记忆：只存内存，不落库。
 * 实现会话记忆的功能，即用户和助手之间的对话记录。
 * 只保存最终的用户/助手消息，不保存中间 tool 消息。
 * 每个 session 最多 10 条，超过就删最旧的。
 */

@Component
public class SessionStore {

    private static final int MAX_MESSAGES = 10;

    // 核心存储：Key 是 sessionId，Value 是一个双端队列（保存聊天记录）
    private final Map<String, Deque<ChatMessage>> sessions = new ConcurrentHashMap<>();

    /**
     * 取某个会话的历史消息。
     * 返回的是副本，AgentService 可以随便往里 add，不会影响缓存。
     */
    public List<ChatMessage> history(String sessionId) {
        // 1. 根据 sessionId 找到对应的双端队列，找不到就说明是新对话
        Deque<ChatMessage> deque = sessions.get(sessionId);
        if (deque == null) {
            return List.of();
        }

        // 2. 上锁：防止在拷贝的时候，别的线程刚好往里面塞新消息
        synchronized (deque) {
            // 3. 防御性拷贝：返回一个全新的 List，而不是把原内存地址丢出去
            return new ArrayList<>(deque);
        }
    }

    /**
     * 一轮对话结束后，把 user 和最终 assistant 存进去。
     *
     * 注意：不要存 tool 消息；tool 消息只在当前请求的 messages 里用。
     */
    public void append(String sessionId, ChatMessage user, ChatMessage assistant) {
        // 1. 找这个会话的队列；如果没有，就新建一个
        Deque<ChatMessage> deque = sessions.computeIfAbsent(
                sessionId, key -> new ArrayDeque<>()
        );

        // 2. 多线程安全，上锁：防止在往队列里塞消息的时候，别的线程刚好往里面塞新消息（即两个用户同时发消息）
        synchronized (deque) {
            // 3. 把用户和 AI 的话塞到队尾
            if (user != null) {
                deque.addLast(user);
            }
            if (assistant != null) {
                deque.addLast(assistant);
            }

            // 4. 滑动窗口：如果超过 10 条，就把最早的一条踢出去
            while (deque.size() > MAX_MESSAGES) {
                deque.removeFirst();
            }
        }
    }


    //当用户重新开始对话或者点击清除会话时，直接清空之前的会话记录
    public void clear(String sessionId) {
        sessions.remove(sessionId);
    }


}
