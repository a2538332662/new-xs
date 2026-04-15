package com.clashcube.api.chat;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

/**
 * 联调用：POST /chat/send 写入分片队列，GET /chat/stream 按 sessionId 消费并输出 SSE。
 */
@Component
public class ChatStreamRegistry {
  public static final String DONE = "\0__DONE__\0";

  private final ConcurrentHashMap<String, LinkedBlockingQueue<String>> queues = new ConcurrentHashMap<>();

  public void ensureQueue(String sessionId) {
    queues.putIfAbsent(sessionId, new LinkedBlockingQueue<>());
  }

  /** send 完成后推入分片，最后推入 {@link #DONE} */
  public void enqueueChunks(String sessionId, List<String> textChunks) {
    LinkedBlockingQueue<String> q = queues.computeIfAbsent(sessionId, k -> new LinkedBlockingQueue<>());
    for (String c : textChunks) {
      q.offer(c);
    }
    q.offer(DONE);
  }

  /** stream 端等待 send 注册队列（最多约 15s） */
  public LinkedBlockingQueue<String> awaitQueue(String sessionId) throws InterruptedException {
    long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
    while (System.nanoTime() < deadline) {
      LinkedBlockingQueue<String> q = queues.get(sessionId);
      if (q != null) {
        return q;
      }
      Thread.sleep(20);
    }
    return queues.get(sessionId);
  }

  public void removeQueue(String sessionId) {
    queues.remove(sessionId);
  }
}
