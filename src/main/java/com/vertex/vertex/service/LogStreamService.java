package com.vertex.vertex.service;

import jakarta.annotation.PreDestroy;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class LogStreamService {

    private static final int MAX_HISTORY_LINES = 2000;
    private static final long EMITTER_TIMEOUT_MS = 10 * 60 * 1000L;

    private final Map<String, LogSession> sessions = new ConcurrentHashMap<>();
    private final ScheduledExecutorService cleanupExecutor =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "vertex-log-cleanup");
                t.setDaemon(true);
                return t;
            });

    private static final class LogSession {
        final List<String> history = new ArrayList<>();
        SseEmitter emitter;
        boolean completed;
        String finalStatus;
        Object result;
    }

    public void start(String safeId) {
        LogSession previous = sessions.put(safeId, new LogSession());
        if (previous != null) {
            synchronized (previous) {
                if (previous.emitter != null) {
                    try {
                        previous.emitter.send(SseEmitter.event().name("status").data("SUPERSEDED"));
                        previous.emitter.complete();
                    } catch (IOException | IllegalStateException ignored) {
                    }
                    previous.emitter = null;
                }
            }
        }
    }

    public void sendLog(String safeId, String line) {
        LogSession session = sessions.computeIfAbsent(safeId, k -> new LogSession());
        synchronized (session) {
            if (session.history.size() < MAX_HISTORY_LINES) {
                session.history.add(line);
            } else if (session.history.size() == MAX_HISTORY_LINES) {
                session.history.add("[vertex] ...log history truncated...");
            }

            if (session.emitter != null) {
                try {
                    session.emitter.send(SseEmitter.event().name("log").data(line));
                } catch (IOException | IllegalStateException e) {
                    session.emitter = null;
                }
            }
        }
    }

    public void complete(String safeId, String status) {
        complete(safeId, status, null);
    }

    public void complete(String safeId, String status, Object result) {
        LogSession session = sessions.computeIfAbsent(safeId, k -> new LogSession());
        synchronized (session) {
            if (session.completed) {
                return;
            }
            session.completed = true;
            session.finalStatus = status;
            session.result = result;

            if (session.emitter != null) {
                try {
                    if (result != null) {
                        session.emitter.send(
                                SseEmitter.event().name("result").data(result, MediaType.APPLICATION_JSON)
                        );
                    }
                    session.emitter.send(SseEmitter.event().name("status").data(status));
                    session.emitter.complete();
                } catch (IOException | IllegalStateException ignored) {
                } finally {
                    session.emitter = null;
                }
            }
        }

        cleanupExecutor.schedule(() -> sessions.remove(safeId, session), 10, TimeUnit.MINUTES);
    }


    public SseEmitter subscribe(String safeId) {
        SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MS);
        LogSession session = sessions.computeIfAbsent(safeId, k -> new LogSession());

        synchronized (session) {
            for (String line : session.history) {
                try {
                    emitter.send(SseEmitter.event().name("log").data(line));
                } catch (IOException | IllegalStateException e) {
                    emitter.completeWithError(e);
                    return emitter;
                }
            }

            if (session.completed) {
                try {
                    if (session.result != null) {
                        emitter.send(SseEmitter.event().name("result").data(session.result, MediaType.APPLICATION_JSON));
                    }
                    emitter.send(SseEmitter.event().name("status").data(session.finalStatus));
                } catch (IOException | IllegalStateException ignored) {
                }
                emitter.complete();
                return emitter;
            }


            if (session.emitter != null) {
                try {
                    session.emitter.complete();
                } catch (Exception ignored) {
                }
            }

            session.emitter = emitter;
            Runnable detach = () -> {
                synchronized (session) {
                    if (session.emitter == emitter) {
                        session.emitter = null;
                    }
                }
            };
            emitter.onCompletion(detach);
            emitter.onTimeout(() -> {
                detach.run();
                emitter.complete();
            });
            emitter.onError(ex -> detach.run());
        }

        return emitter;
    }

    @PreDestroy
    public void shutdown() {
        cleanupExecutor.shutdownNow();
    }
}
